package com.example.simplekb

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

private enum class Mode { LETTERS, SYM1, SYM2 }
private enum class Kind { NORMAL, SPECIAL, ACCENT }

class SimpleKeyboardService : InputMethodService() {

    // ---- раскладки (меняй буквы тут) ----
    private val RU = listOf("йцукенгшщзх", "фывапролджэ", "ячсмитьбю")
    private val EN = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    private val SYM1 = listOf("1234567890", "@#\$%&-+()/", "*\"':;!?")
    private val SYM2 = listOf("~`|•√π÷×¶∆", "€£¥^=_{}[]", "\\<>«»…")
    /** долгое нажатие на букву -> другой символ */
    private val ALTS = mapOf('е' to "ё", 'ь' to "ъ")

    private lateinit var s: KbSettings
    private lateinit var prefs: SharedPreferences
    private var root: KeyboardRoot? = null
    private var dirty = false
    private var mode = Mode.LETTERS
    private var langIndex = 0
    private var shift = 0 // 0 = выкл, 1 = одна заглавная, 2 = caps lock
    private var lastShiftTap = 0L
    private val letterKeys = mutableListOf<Pair<TextView, String>>()
    private var shiftKey: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var repeater: Runnable? = null

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        if (isInputViewShown) rebuild() else dirty = true
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs.sp(this)
        s = KbSettings.load(this)
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
    }

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        s = KbSettings.load(this)
        dirty = false
        val r = KeyboardRoot(this, s, loadBg())
        root = r
        renderKeys()
        return r
    }

    private fun rebuild() {
        setInputView(onCreateInputView())
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (dirty) rebuild()
        if (!restarting) {
            shift = 0
            val cls = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
            mode = if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE)
                Mode.SYM1 else Mode.LETTERS
        }
        renderKeys()
        updateAutoCaps()
    }

    private fun loadBg(): Bitmap? =
        File(filesDir, "bg.jpg").takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    // ---- языки ----
    private fun langs(): List<String> = buildList {
        if (s.ru) add("ru")
        if (s.en) add("en")
        if (isEmpty()) add("en")
    }

    private fun lang(): String = langs().let { it[langIndex % it.size] }
    private fun langName() = if (lang() == "ru") "Русский" else "English"

    private fun cycleLang() {
        if (langs().size > 1) {
            langIndex = (langIndex + 1) % langs().size
            renderKeys()
        }
    }

    private fun showPicker() {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
    }

    // ---- построение клавиш ----
    private fun renderKeys() {
        val r = root ?: return
        r.removeAllViews()
        letterKeys.clear()
        shiftKey = null

        val rows = when (mode) {
            Mode.LETTERS -> if (lang() == "ru") RU else EN
            Mode.SYM1 -> SYM1
            Mode.SYM2 -> SYM2
        }
        val maxLen = rows[0].length

        rows.forEachIndexed { i, chars ->
            val row = newRow()
            val pad = (maxLen - chars.length) / 2f
            if (i < 2 && pad > 0f) row.addView(spacer(pad))
            val side = maxOf(1f, pad)

            if (i == 2) {
                if (mode == Mode.LETTERS) {
                    val k = key(shiftLabel(), side, Kind.SPECIAL) { toggleShift() }
                    shiftKey = k
                    row.addView(k)
                } else {
                    val label = if (mode == Mode.SYM1) "=\\<" else "1/2"
                    row.addView(key(label, side, Kind.SPECIAL) {
                        mode = if (mode == Mode.SYM1) Mode.SYM2 else Mode.SYM1
                        renderKeys()
                    })
                }
            }

            for (c in chars) {
                val label = c.toString()
                val altText = ALTS[c]
                val altAction: (() -> Unit)? =
                    if (mode == Mode.LETTERS && altText != null) ({ commit(altText) }) else null
                val k = if (mode == Mode.LETTERS) {
                    key(label, 1f, alt = altAction) { typeLetter(label) }
                } else {
                    key(label, 1f) { commit(label) }
                }
                if (mode == Mode.LETTERS) letterKeys.add(k to label)
                row.addView(k)
            }

            if (i == 2) {
                row.addView(key("⌫", side, Kind.SPECIAL, repeat = true) { backspace() })
            }
            if (i < 2 && pad > 0f) row.addView(spacer(pad))
        }

        val bottom = newRow()
        if (mode == Mode.LETTERS) {
            bottom.addView(key("123", 1.5f, Kind.SPECIAL) { mode = Mode.SYM1; renderKeys() })
        } else {
            bottom.addView(key("ABC", 1.5f, Kind.SPECIAL) { mode = Mode.LETTERS; renderKeys() })
        }
        bottom.addView(key("🌐", 1.2f, Kind.SPECIAL, alt = { showPicker() }) { cycleLang() })
        bottom.addView(key(",", 1f) { commit(",") })
        bottom.addView(key(langName(), 4f) { commit(" ") })
        bottom.addView(key(".", 1f) { commit(".") })
        bottom.addView(key("↵", 1.5f, Kind.ACCENT) { enter() })

        setShift(shift)
    }

    private fun newRow(): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(s.keyHeight) + dp(s.gap))
        root?.addView(row)
        return row
    }

    private fun spacer(w: Float) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, MATCH_PARENT, w)
    }

    private fun key(
        label: String, weight: Float, kind: Kind = Kind.NORMAL,
        repeat: Boolean = false, alt: (() -> Unit)? = null,
        onPress: () -> Unit
    ): TextView {
        val g = dp(s.gap) / 2
        val tv = TextView(this)
        tv.text = label
        tv.gravity = Gravity.CENTER
        tv.setSingleLine()
        tv.setTextColor(s.text)
        val size = if (label.length > 2) s.textSp * 0.7f else s.textSp.toFloat()
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        tv.background = keyBg(kind)
        tv.layoutParams = LinearLayout.LayoutParams(0, MATCH_PARENT, weight).apply { setMargins(g, g, g, g) }

        var longDone = false
        val longRun = Runnable { longDone = true; haptic(tv); alt?.invoke() }

        tv.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    haptic(v)
                    longDone = false
                    if (alt != null) {
                        handler.postDelayed(longRun, 400)
                    } else {
                        onPress()
                        if (repeat) startRepeat(onPress)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    handler.removeCallbacks(longRun)
                    stopRepeat()
                    if (alt != null && !longDone) onPress()
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    handler.removeCallbacks(longRun)
                    stopRepeat()
                }
            }
            true
        }
        return tv
    }

    private fun keyBg(kind: Kind): Drawable {
        val rgb = when (kind) {
            Kind.NORMAL -> s.key
            Kind.SPECIAL -> blend(s.key, s.text, 0.14f)
            Kind.ACCENT -> s.accent
        }
        val alpha = if (kind == Kind.ACCENT) 100 else s.keyAlpha
        val pressed = blend(rgb, s.text, 0.28f)
        val radius = dp(s.radius).toFloat()
        fun shape(c: Int) = GradientDrawable().apply { cornerRadius = radius; setColor(c) }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), shape(withAlpha(pressed, maxOf(alpha, 70))))
            addState(intArrayOf(), shape(withAlpha(rgb, alpha)))
        }
    }

    private fun haptic(v: View) {
        if (s.haptic) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    private fun startRepeat(action: () -> Unit) {
        stopRepeat()
        val r = object : Runnable {
            override fun run() {
                action()
                handler.postDelayed(this, 45)
            }
        }
        repeater = r
        handler.postDelayed(r, 380)
    }

    private fun stopRepeat() {
        repeater?.let { handler.removeCallbacks(it) }
        repeater = null
    }

    // ---- Shift ----
    private fun shiftLabel() = if (shift == 2) "⇪" else "⇧"

    private fun setShift(v: Int) {
        shift = v
        for ((tv, ch) in letterKeys) tv.text = if (v > 0) ch.uppercase() else ch
        shiftKey?.let {
            it.text = shiftLabel()
            it.background = keyBg(if (v > 0) Kind.ACCENT else Kind.SPECIAL)
        }
    }

    private fun toggleShift() {
        val now = SystemClock.uptimeMillis()
        val next = when (shift) {
            2 -> 0
            1 -> if (now - lastShiftTap < 350) 2 else 0
            else -> 1
        }
        lastShiftTap = now
        setShift(next)
    }

    private fun updateAutoCaps() {
        if (shift == 2 || mode != Mode.LETTERS) return
        val ei = currentInputEditorInfo ?: return
        val ic = currentInputConnection ?: return
        val caps = if (ei.inputType != InputType.TYPE_NULL) ic.getCursorCapsMode(ei.inputType) else 0
        val want = if (caps != 0) 1 else 0
        if (want != shift) setShift(want)
    }

    // ---- ввод ----
    private fun typeLetter(ch: String) {
        val t = if (shift > 0) ch.uppercase() else ch
        if (shift == 1) setShift(0)
        commit(t)
    }

    private fun commit(t: String) {
        currentInputConnection?.commitText(t, 1)
        updateAutoCaps()
    }

    private fun backspace() {
        val ic = currentInputConnection ?: return
        if (TextUtils.isEmpty(ic.getSelectedText(0))) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        } else {
            ic.commitText("", 1)
        }
        updateAutoCaps()
    }

    private fun enter() {
        val ic = currentInputConnection ?: return
        val opts = currentInputEditorInfo?.imeOptions ?: 0
        val action = opts and EditorInfo.IME_MASK_ACTION
        val noAction = (opts and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (!noAction && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
        updateAutoCaps()
    }
}

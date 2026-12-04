package com.example.simplekb

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File
import kotlin.math.max

@Suppress("DEPRECATION")
class SettingsActivity : Activity() {

    private companion object {
        val BG = 0xFF0F1014.toInt()
        val CARD = 0xFF1A1B21.toInt()
        val FIELD = 0xFF262830.toInt()
        val TEXT = 0xFFEDEDF0.toInt()
        val SUB = 0xFF9A9CA6.toInt()
        val ACCENT = 0xFF6FA8FF.toInt()
        val OFF = 0xFF3A3C46.toInt()
        const val REQ_IMAGE = 1
    }

    private lateinit var sp: SharedPreferences
    private lateinit var col: LinearLayout
    private lateinit var preview: ImageView
    private val fields = LinkedHashMap<String, EditText>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sp = Prefs.sp(this)
        window.statusBarColor = BG
        window.navigationBarColor = BG

        col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(32))
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(BG)
            addView(col)
        }
        scroll.setOnApplyWindowInsetsListener { v, i ->
            v.setPadding(0, i.systemWindowInsetTop, 0, i.systemWindowInsetBottom)
            i
        }
        setContentView(scroll)

        col.addView(tv("Simple Keyboard", 30f, TEXT, true))
        col.addView(tv("Настройки клавиатуры", 14f, SUB).apply { setPadding(0, dp(2), 0, 0) })

        // ---- Установка ----
        val c1 = card("Установка")
        btn(c1, "1. Включить клавиатуру", true) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        btn(c1, "2. Выбрать Simple Keyboard", false) {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }
        c1.addView(field().apply {
            hint = "Нажми сюда, чтобы проверить клавиатуру"
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12) }
        })

        // ---- Тема ----
        val c2 = card("Тема")
        val presetRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, dp(4))
        }
        for (p in KbSettings.PRESETS) {
            presetRow.addView(Button(this).apply {
                this.text = p.name
                setAllCaps(false)
                textSize = 12f
                setTextColor(p.text)
                stateListAnimator = null
                background = GradientDrawable().apply {
                    setColor(p.key)
                    setStroke(dp(2), p.accent)
                    cornerRadius = dp(12).toFloat()
                }
                setOnClickListener { applyPreset(p) }
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                    leftMargin = dp(3); rightMargin = dp(3)
                }
            })
        }
        c2.addView(presetRow)
        colorField(c2, "bg", "Фон клавиатуры", KbSettings.DEF_BG)
        colorField(c2, "key", "Клавиши", KbSettings.DEF_KEY)
        colorField(c2, "text", "Текст", KbSettings.DEF_TEXT)
        colorField(c2, "accent", "Акцент (Enter, Shift)", KbSettings.DEF_ACCENT)

        // ---- Клавиши ----
        val c3 = card("Клавиши")
        slider(c3, "Высота клавиш (dp)", "key_height", 36, 80, KbSettings.DEF_HEIGHT)
        slider(c3, "Размер текста (sp)", "text_sp", 12, 30, KbSettings.DEF_TEXT_SP)
        slider(c3, "Скругление (dp)", "radius", 0, 24, KbSettings.DEF_RADIUS)
        slider(c3, "Расстояние между клавишами (dp)", "gap", 0, 10, KbSettings.DEF_GAP)
        slider(c3, "Непрозрачность клавиш (%)", "key_alpha", 0, 100, KbSettings.DEF_ALPHA)

        // ---- Ввод ----
        val cIn = card("Ввод")
        switch(cIn, "Вибрация при нажатии", "haptic")
        segmented(cIn, "Заглавные буквы", "caps_mode", listOf("Выкл", "Предложение", "Каждое слово"), 1)

        // ---- Дополнительный ряд ----
        val c4 = card(
            "Дополнительный ряд",
            "Крайние клавиши: в начало и в конец текста, рядом с ними: на символ влево и вправо. Между ними действия."
        )
        switch(c4, "Показывать ряд", "extra_row")
        slider(c4, "Высота ряда (dp)", "extra_height", 28, 56, KbSettings.DEF_EXTRA_HEIGHT)
        switch(c4, "Выбрать всё", "act_all")
        switch(c4, "Копировать", "act_copy")
        switch(c4, "Вставить", "act_paste")
        switch(c4, "Вырезать", "act_cut")

        // ---- Фото ----
        val c5 = card("Фоновое фото")
        preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply { setColor(FIELD); cornerRadius = dp(14).toFloat() }
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(130)).apply { topMargin = dp(8) }
        }
        c5.addView(preview)
        btn(c5, "Выбрать фото", true) {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
            startActivityForResult(i, REQ_IMAGE)
        }
        btn(c5, "Убрать фото", false) {
            File(filesDir, "bg.jpg").delete()
            bumpBg()
            refreshPreview()
        }
        slider(c5, "Затемнение фото (%)", "dim", 0, 90, KbSettings.DEF_DIM)

        // ---- Прочее ----
        val c6 = card("Раскладки")
        switch(c6, "Русская раскладка", "ru")
        switch(c6, "Английская раскладка", "en")

        refreshPreview()
    }

    // ---------- UI-помощники ----------
    private fun rounded(color: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun tv(t: String, size: Float, color: Int, bold: Boolean = false): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = size
        v.setTextColor(color)
        if (bold) v.setTypeface(null, Typeface.BOLD)
        return v
    }

    private fun card(title: String, hint: String? = null): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.background = rounded(CARD, 20)
        c.setPadding(dp(16), dp(14), dp(16), dp(16))
        c.layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(14) }
        c.addView(tv(title, 17f, TEXT, true))
        if (hint != null) {
            c.addView(tv(hint, 13f, SUB).apply { setPadding(0, dp(3), 0, dp(4)) })
        }
        col.addView(c)
        return c
    }

    private fun btn(parent: ViewGroup, t: String, primary: Boolean, onClick: () -> Unit) {
        val fill = if (primary) ACCENT else FIELD
        parent.addView(Button(this).apply {
            this.text = t
            setAllCaps(false)
            textSize = 15f
            setTextColor(if (primary) BG else TEXT)
            stateListAnimator = null
            minimumHeight = dp(48)
            background = RippleDrawable(
                ColorStateList.valueOf(0x33FFFFFF), rounded(fill, 14), rounded(Color.WHITE, 14)
            )
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(10) }
        })
    }

    private fun field(): EditText {
        val e = EditText(this)
        e.setTextColor(TEXT)
        e.setHintTextColor(SUB)
        e.textSize = 15f
        e.setSingleLine()
        e.background = rounded(FIELD, 12)
        e.setPadding(dp(14), dp(12), dp(14), dp(12))
        return e
    }

    private fun switch(parent: ViewGroup, title: String, key: String) {
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        parent.addView(Switch(this).apply {
            this.text = title
            textSize = 15f
            setTextColor(TEXT)
            isChecked = sp.getBoolean(key, true)
            thumbTintList = ColorStateList(states, intArrayOf(ACCENT, 0xFF8A8C96.toInt()))
            trackTintList = ColorStateList(states, intArrayOf(withAlpha(ACCENT, 50), OFF))
            setOnCheckedChangeListener { _, c -> sp.edit().putBoolean(key, c).apply() }
            setPadding(0, dp(10), 0, dp(10))
        })
    }

    private fun slider(parent: ViewGroup, title: String, key: String, lo: Int, hi: Int, def: Int) {
        val v0 = sp.getInt(key, def)
        val label = tv("$title: $v0", 14f, SUB).apply { setPadding(0, dp(12), 0, 0) }
        parent.addView(label)
        parent.addView(SeekBar(this).apply {
            max = hi - lo
            progress = v0 - lo
            progressTintList = ColorStateList.valueOf(ACCENT)
            thumbTintList = ColorStateList.valueOf(ACCENT)
            progressBackgroundTintList = ColorStateList.valueOf(OFF)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    label.text = "$title: ${p + lo}"
                    if (fromUser) sp.edit().putInt(key, p + lo).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })
    }

    private fun segmented(parent: ViewGroup, title: String, key: String, options: List<String>, def: Int) {
        parent.addView(tv(title, 14f, SUB).apply { setPadding(0, dp(12), 0, dp(6)) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val buttons = mutableListOf<Button>()
        fun refresh() {
            val cur = sp.getInt(key, def)
            buttons.forEachIndexed { i, b ->
                val on = i == cur
                b.background = rounded(if (on) ACCENT else FIELD, 12)
                b.setTextColor(if (on) BG else TEXT)
            }
        }
        options.forEachIndexed { i, name ->
            val b = Button(this).apply {
                this.text = name
                setAllCaps(false)
                textSize = 12f
                stateListAnimator = null
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                    leftMargin = dp(3); rightMargin = dp(3)
                }
                setOnClickListener { sp.edit().putInt(key, i).apply(); refresh() }
            }
            buttons.add(b)
            row.addView(b)
        }
        refresh()
        parent.addView(row)
    }

    private fun hex(c: Int) = String.format("#%06X", c and 0xFFFFFF)

    private fun colorField(parent: ViewGroup, key: String, title: String, def: Int) {
        parent.addView(tv(title, 14f, SUB).apply { setPadding(0, dp(12), 0, dp(4)) })

        val swatch = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(sp.getInt(key, def))
            setStroke(dp(1), 0x55FFFFFF)
        }
        val dot = View(this).apply {
            background = swatch
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply { rightMargin = dp(12) }
        }
        val et = field()
        et.setText(hex(sp.getInt(key, def)))
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or
                InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        et.layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        et.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(e: Editable?) {
                val t = e.toString().trim()
                if (t.length == 7 && t.startsWith("#")) {
                    try {
                        val color = Color.parseColor(t)
                        sp.edit().putInt(key, color).apply()
                        swatch.setColor(color)
                    } catch (_: IllegalArgumentException) {
                    }
                }
            }
        })
        fields[key] = et

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(dot)
            addView(et)
        }
        parent.addView(row)
    }

    private fun applyPreset(p: Preset) {
        sp.edit().putInt("bg", p.bg).putInt("key", p.key)
            .putInt("text", p.text).putInt("accent", p.accent).apply()
        fields["bg"]?.setText(hex(p.bg))
        fields["key"]?.setText(hex(p.key))
        fields["text"]?.setText(hex(p.text))
        fields["accent"]?.setText(hex(p.accent))
    }

    // ---------- фото ----------
    private fun bumpBg() = sp.edit().putLong("bg_version", System.currentTimeMillis()).apply()

    private fun refreshPreview() {
        val f = File(filesDir, "bg.jpg")
        if (f.exists()) {
            val o = BitmapFactory.Options().apply { inSampleSize = 2 }
            preview.setImageBitmap(BitmapFactory.decodeFile(f.path, o))
            preview.visibility = View.VISIBLE
        } else {
            preview.setImageDrawable(null)
            preview.visibility = View.GONE
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_IMAGE && resultCode == RESULT_OK) {
            data?.data?.let { saveBackground(it) }
        }
    }

    private fun saveBackground(uri: Uri) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp: Bitmap = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: throw IllegalStateException("decode failed")

            val orientation = contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
            val deg = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (deg != 0f) {
                bmp = Bitmap.createBitmap(
                    bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg) }, true
                )
            }
            File(filesDir, "bg.jpg").outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bumpBg()
            refreshPreview()
            Toast.makeText(this, "Фото установлено", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось загрузить фото", Toast.LENGTH_LONG).show()
        }
    }
}

package com.example.simplekb

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File
import kotlin.math.max

class SettingsActivity : Activity() {

    private lateinit var sp: SharedPreferences
    private lateinit var col: LinearLayout
    private val fields = LinkedHashMap<String, EditText>()
    private val reqImage = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sp = Prefs.sp(this)

        col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(40))
        }
        val scroll = ScrollView(this).apply { addView(col) }
        scroll.setOnApplyWindowInsetsListener { v, i ->
            @Suppress("DEPRECATION")
            v.setPadding(0, i.systemWindowInsetTop, 0, i.systemWindowInsetBottom)
            i
        }
        setContentView(scroll)

        label("Simple Keyboard", 26f, true)

        label("Установка", 18f, true)
        button("1. Включить клавиатуру в настройках") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        button("2. Выбрать Simple Keyboard") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }
        col.addView(EditText(this).apply { hint = "Нажми сюда, чтобы проверить клавиатуру" })

        label("Тема", 18f, true)
        val presetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (p in KbSettings.PRESETS) {
            presetRow.addView(Button(this).apply {
                text = p.name
                setAllCaps(false)
                setOnClickListener { applyPreset(p) }
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            })
        }
        col.addView(presetRow)

        colorField("bg", "Фон (#RRGGBB)", KbSettings.DEF_BG)
        colorField("key", "Клавиши", KbSettings.DEF_KEY)
        colorField("text", "Текст", KbSettings.DEF_TEXT)
        colorField("accent", "Акцент (Enter, Shift)", KbSettings.DEF_ACCENT)

        label("Размеры и вид", 18f, true)
        slider("Высота клавиш (dp)", "key_height", 36, 80, KbSettings.DEF_HEIGHT)
        slider("Размер текста (sp)", "text_sp", 12, 30, KbSettings.DEF_TEXT_SP)
        slider("Скругление (dp)", "radius", 0, 24, KbSettings.DEF_RADIUS)
        slider("Расстояние между клавишами (dp)", "gap", 0, 10, KbSettings.DEF_GAP)
        slider("Непрозрачность клавиш (%)", "key_alpha", 0, 100, KbSettings.DEF_ALPHA)

        label("Фоновое фото", 18f, true)
        button("Выбрать фото") {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
            startActivityForResult(i, reqImage)
        }
        button("Убрать фото") {
            File(filesDir, "bg.jpg").delete()
            bumpBg()
        }
        slider("Затемнение фото (%)", "dim", 0, 90, KbSettings.DEF_DIM)

        label("Прочее", 18f, true)
        switch("Вибрация при нажатии", "haptic")
        switch("Русская раскладка", "ru")
        switch("Английская раскладка", "en")
    }

    // ---------- UI-помощники ----------
    private fun label(t: String, size: Float = 14f, bold: Boolean = false): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = size
        if (bold) tv.setTypeface(null, Typeface.BOLD)
        tv.setPadding(0, dp(14), 0, dp(4))
        col.addView(tv)
        return tv
    }

    private fun button(t: String, onClick: () -> Unit) {
        col.addView(Button(this).apply {
            text = t
            setAllCaps(false)
            setOnClickListener { onClick() }
        })
    }

    private fun switch(title: String, key: String) {
        col.addView(Switch(this).apply {
            text = title
            isChecked = sp.getBoolean(key, true)
            setOnCheckedChangeListener { _, c -> sp.edit().putBoolean(key, c).apply() }
        })
    }

    private fun slider(title: String, key: String, lo: Int, hi: Int, def: Int) {
        val v0 = sp.getInt(key, def)
        val tv = label("$title: $v0")
        col.addView(SeekBar(this).apply {
            max = hi - lo
            progress = v0 - lo
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    tv.text = "$title: ${p + lo}"
                    if (fromUser) sp.edit().putInt(key, p + lo).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })
    }

    private fun hex(c: Int) = String.format("#%06X", c and 0xFFFFFF)

    private fun colorField(key: String, title: String, def: Int) {
        label(title)
        val et = EditText(this)
        et.setText(hex(sp.getInt(key, def)))
        et.setSingleLine()
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or
                InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        et.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(e: Editable?) {
                val t = e.toString().trim()
                if (t.length == 7 && t.startsWith("#")) {
                    try {
                        sp.edit().putInt(key, Color.parseColor(t)).apply()
                    } catch (_: IllegalArgumentException) {
                    }
                }
            }
        })
        fields[key] = et
        col.addView(et)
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

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqImage && resultCode == RESULT_OK) {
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
            Toast.makeText(this, "Фото установлено", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось загрузить фото", Toast.LENGTH_LONG).show()
        }
    }
}

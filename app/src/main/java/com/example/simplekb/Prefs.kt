package com.example.simplekb

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

object Prefs {
    fun sp(c: Context): SharedPreferences = c.getSharedPreferences("kb", Context.MODE_PRIVATE)
}

class Preset(val name: String, val bg: Int, val key: Int, val text: Int, val accent: Int)

data class KbSettings(
    val bg: Int, val key: Int, val text: Int, val accent: Int,
    val keyHeight: Int, val textSp: Int, val radius: Int, val gap: Int,
    val keyAlpha: Int, val dim: Int,
    val haptic: Boolean, val ru: Boolean, val en: Boolean,
    val extraRow: Boolean, val extraHeight: Int,
    val actAll: Boolean, val actCopy: Boolean, val actPaste: Boolean, val actCut: Boolean,
    val capsMode: Int // 0 = выкл, 1 = начало предложения, 2 = каждое слово
) {
    companion object {
        val DEF_BG = 0xFF1B1B1F.toInt()
        val DEF_KEY = 0xFF2E2F36.toInt()
        val DEF_TEXT = 0xFFEDEDED.toInt()
        val DEF_ACCENT = 0xFF6FA8FF.toInt()
        const val DEF_HEIGHT = 52
        const val DEF_TEXT_SP = 20
        const val DEF_RADIUS = 8
        const val DEF_GAP = 4
        const val DEF_ALPHA = 100
        const val DEF_DIM = 35
        const val DEF_EXTRA_HEIGHT = 40

        val PRESETS = listOf(
            Preset("Тёмная", DEF_BG, DEF_KEY, DEF_TEXT, DEF_ACCENT),
            Preset("Светлая", 0xFFE9EAEE.toInt(), 0xFFFFFFFF.toInt(), 0xFF1B1B1F.toInt(), 0xFF3D6DF2.toInt()),
            Preset("AMOLED", 0xFF000000.toInt(), 0xFF161616.toInt(), 0xFFFFFFFF.toInt(), 0xFF00C2A8.toInt()),
            Preset("Мята", 0xFFDDEFE6.toInt(), 0xFFF6FFFA.toInt(), 0xFF173A2C.toInt(), 0xFF2FA37A.toInt())
        )

        fun load(c: Context): KbSettings {
            val p = Prefs.sp(c)
            return KbSettings(
                bg = p.getInt("bg", DEF_BG),
                key = p.getInt("key", DEF_KEY),
                text = p.getInt("text", DEF_TEXT),
                accent = p.getInt("accent", DEF_ACCENT),
                keyHeight = p.getInt("key_height", DEF_HEIGHT),
                textSp = p.getInt("text_sp", DEF_TEXT_SP),
                radius = p.getInt("radius", DEF_RADIUS),
                gap = p.getInt("gap", DEF_GAP),
                keyAlpha = p.getInt("key_alpha", DEF_ALPHA),
                dim = p.getInt("dim", DEF_DIM),
                haptic = p.getBoolean("haptic", true),
                ru = p.getBoolean("ru", true),
                en = p.getBoolean("en", true),
                extraRow = p.getBoolean("extra_row", true),
                extraHeight = p.getInt("extra_height", DEF_EXTRA_HEIGHT),
                actAll = p.getBoolean("act_all", true),
                actCopy = p.getBoolean("act_copy", true),
                actPaste = p.getBoolean("act_paste", true),
                actCut = p.getBoolean("act_cut", true),
                capsMode = p.getInt("caps_mode", 1)
            )
        }
    }
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

/** rgb + прозрачность в процентах (0..100) */
fun withAlpha(rgb: Int, pct: Int): Int = (rgb and 0x00FFFFFF) or ((pct.coerceIn(0, 100) * 255 / 100) shl 24)

fun blend(a: Int, b: Int, r: Float): Int {
    fun ch(sh: Int) = (((a shr sh) and 0xFF) * (1 - r) + ((b shr sh) and 0xFF) * r).toInt()
    return Color.rgb(ch(16), ch(8), ch(0))
}

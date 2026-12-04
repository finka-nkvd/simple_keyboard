package com.example.simplekb

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.view.WindowInsets
import android.widget.LinearLayout
import kotlin.math.max

/**
 * Корневой вид клавиатуры: рисует фон (цвет или фото + затемнение).
 * Отступов нет намеренно: клавиши занимают всё место, мёртвых зон между ними нет.
 */
class KeyboardRoot(
    context: Context,
    private val s: KbSettings,
    private val bmp: Bitmap?
) : LinearLayout(context) {

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val src = Rect()
    private val dst = Rect()

    init {
        orientation = VERTICAL
        setWillNotDraw(false)
        // На Android 15+ клавиатура рисуется под навигационной панелью — добавляем отступ снизу
        setOnApplyWindowInsetsListener { v, ins ->
            val nav = if (Build.VERSION.SDK_INT >= 35)
                ins.getInsets(WindowInsets.Type.navigationBars()).bottom else 0
            v.setPadding(0, 0, 0, nav)
            ins
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(s.bg)
        val b = bmp
        if (b != null && width > 0 && height > 0) {
            val scale = max(width / b.width.toFloat(), height / b.height.toFloat())
            val sw = width / scale
            val sh = height / scale
            src.set(
                ((b.width - sw) / 2).toInt(), ((b.height - sh) / 2).toInt(),
                ((b.width + sw) / 2).toInt(), ((b.height + sh) / 2).toInt()
            )
            dst.set(0, 0, width, height)
            canvas.drawBitmap(b, src, dst, paint)
            canvas.drawColor(Color.argb(s.dim * 255 / 100, 0, 0, 0))
        }
        super.onDraw(canvas)
    }
}

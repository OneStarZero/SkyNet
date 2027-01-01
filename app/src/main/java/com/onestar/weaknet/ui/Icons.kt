package com.onestar.weaknet.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

enum class Ic { COPY, BACK, CHEVRON, CHEV_UP, CHEV_DOWN, GEAR, EDIT, PLUS, GLOBAL, UP, DOWN, PAUSE, PLAY, STOP, OPEN, TRASH, CHECK, RADIO_ON, RADIO_OFF, SIGNAL, LOGO }

class IconDrawable(private val kind: Ic, private val color: Int, private val sizePx: Int = 0) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path()
    private val rect = RectF()

    override fun getIntrinsicWidth() = if (sizePx > 0) sizePx else -1
    override fun getIntrinsicHeight() = if (sizePx > 0) sizePx else -1
    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    private fun stroke(width: Float = 2f) { p.style = Paint.Style.STROKE; p.strokeWidth = width; p.color = color }
    private fun fill() { p.style = Paint.Style.FILL; p.color = color }

    private fun poly(c: Canvas, closed: Boolean, vararg pts: Float) {
        path.reset()
        path.moveTo(pts[0], pts[1])
        var i = 2
        while (i < pts.size) { path.lineTo(pts[i], pts[i + 1]); i += 2 }
        if (closed) path.close()
        c.drawPath(path, p)
    }

    override fun draw(c: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val s = minOf(b.width(), b.height()) / 24f
        c.save()
        c.translate(b.exactCenterX() - 12f * s, b.exactCenterY() - 12f * s)
        c.scale(s, s)
        when (kind) {
            Ic.BACK -> { stroke(2.2f); poly(c, false, 19f, 12f, 5f, 12f); poly(c, false, 12f, 5f, 5f, 12f, 12f, 19f) }
            Ic.CHEVRON -> { stroke(2.2f); poly(c, false, 9f, 5f, 16f, 12f, 9f, 19f) }
            Ic.CHEV_UP -> { stroke(2.4f); poly(c, false, 5f, 15f, 12f, 8f, 19f, 15f) }
            Ic.CHEV_DOWN -> { stroke(2.4f); poly(c, false, 5f, 9f, 12f, 16f, 19f, 9f) }
            Ic.COPY -> {
                stroke(1.9f)
                rect.set(9f, 9f, 20f, 20f); c.drawRoundRect(rect, 2.5f, 2.5f, p)
                poly(c, false, 5f, 15f, 5f, 6f, 6f, 5f, 15f, 5f)
            }
            Ic.PLUS -> { stroke(2.2f); poly(c, false, 12f, 5f, 12f, 19f); poly(c, false, 5f, 12f, 19f, 12f) }
            Ic.UP -> { stroke(2.2f); poly(c, false, 12f, 19f, 12f, 5f); poly(c, false, 6f, 11f, 12f, 5f, 18f, 11f) }
            Ic.DOWN -> { stroke(2.2f); poly(c, false, 12f, 5f, 12f, 19f); poly(c, false, 6f, 13f, 12f, 19f, 18f, 13f) }
            Ic.CHECK -> { stroke(2.4f); poly(c, false, 5f, 13f, 10f, 18f, 19f, 7f) }
            Ic.EDIT -> {
                stroke(1.9f)
                poly(c, true, 4f, 20f, 5f, 15.5f, 16f, 4.5f, 19.5f, 8f, 8.5f, 19f)
                poly(c, false, 13.5f, 7f, 17f, 10.5f)
            }
            Ic.TRASH -> {
                stroke(1.9f)
                poly(c, false, 4f, 7f, 20f, 7f)
                poly(c, false, 9f, 7f, 9f, 4f, 15f, 4f, 15f, 7f)
                poly(c, false, 6f, 7f, 7f, 20f, 17f, 20f, 18f, 7f)
                poly(c, false, 10f, 11f, 10f, 16f)
                poly(c, false, 14f, 11f, 14f, 16f)
            }
            Ic.OPEN -> {
                stroke(2f)
                poly(c, false, 10f, 5f, 5f, 5f, 5f, 19f, 19f, 19f, 19f, 14f)
                poly(c, false, 14f, 4f, 20f, 4f, 20f, 10f)
                poly(c, false, 20f, 4f, 11f, 13f)
            }
            Ic.PAUSE -> {
                fill()
                rect.set(6f, 5f, 10f, 19f); c.drawRoundRect(rect, 1.2f, 1.2f, p)
                rect.set(14f, 5f, 18f, 19f); c.drawRoundRect(rect, 1.2f, 1.2f, p)
            }
            Ic.PLAY -> { fill(); p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = 1.6f; poly(c, true, 8f, 5.5f, 19f, 12f, 8f, 18.5f) }
            Ic.STOP -> { fill(); rect.set(6f, 6f, 18f, 18f); c.drawRoundRect(rect, 2.5f, 2.5f, p) }
            Ic.GLOBAL -> {
                stroke(1.8f)
                c.drawCircle(12f, 12f, 9f, p)
                rect.set(8f, 3f, 16f, 21f); c.drawOval(rect, p)
                poly(c, false, 3f, 12f, 21f, 12f)
            }
            Ic.RADIO_ON -> { stroke(1.9f); c.drawCircle(12f, 12f, 8.5f, p); fill(); c.drawCircle(12f, 12f, 4.5f, p) }
            Ic.RADIO_OFF -> { stroke(1.9f); c.drawCircle(12f, 12f, 8.5f, p) }
            Ic.GEAR -> gear(c)
            Ic.SIGNAL -> signal(c, color, color, color)
            Ic.LOGO -> signal(c, 0xFF35D0C0.toInt(), 0xFF4DA3FF.toInt(), 0xFFFF8A5A.toInt())
        }
        c.restore()
    }

    private fun gear(c: Canvas) {
        stroke(1.8f)
        path.reset()
        for (i in 0 until 8) {
            val t = i * 45.0
            val pts = doubleArrayOf(t - 17, 7.2, t - 9, 9.8, t + 9, 9.8, t + 17, 7.2)
            var k = 0
            while (k < 8) {
                val a = Math.toRadians(pts[k]); val r = pts[k + 1]
                val x = (12 + r * Math.cos(a)).toFloat(); val y = (12 + r * Math.sin(a)).toFloat()
                if (i == 0 && k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                k += 2
            }
        }
        path.close()
        c.drawPath(path, p)
        c.drawCircle(12f, 12f, 3f, p)
    }

    private fun signal(c: Canvas, c1: Int, c2: Int, c3: Int) {
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.2f
        rect.set(12f - 4.5f, 18f - 4.5f, 12f + 4.5f, 18f + 4.5f)
        p.color = c1; c.drawArc(rect, -135f, 90f, false, p)
        rect.set(12f - 9f, 18f - 9f, 12f + 9f, 18f + 9f)
        p.color = c2; c.drawArc(rect, -135f, 90f, false, p)
        rect.set(12f - 13.5f, 18f - 13.5f, 12f + 13.5f, 18f + 13.5f)
        p.color = c3
        for (st in floatArrayOf(-135f, -101f, -67f)) c.drawArc(rect, st, 22f, false, p)
        p.style = Paint.Style.FILL; p.color = c1
        c.drawCircle(12f, 18.5f, 1.8f, p)
    }
}

object Icons {
    fun drawable(c: Context, k: Ic, sizeDp: Int, color: Int) = IconDrawable(k, color, Ui.dp(c, sizeDp))

    fun view(c: Context, k: Ic, sizeDp: Int, color: Int): ImageView = ImageView(c).apply {
        setImageDrawable(drawable(c, k, sizeDp, color))
        scaleType = ImageView.ScaleType.CENTER
    }
}

class IconLabel(c: Context, sp: Float = 14f, bold: Boolean = true) : LinearLayout(c) {
    private val iv = ImageView(c)
    private val tv = TextView(c)
    var text: CharSequence
        get() = tv.text
        set(v) { tv.text = v }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        tv.textSize = sp
        if (bold) tv.typeface = Typeface.DEFAULT_BOLD
        addView(iv)
        addView(tv, LayoutParams(-2, -2).apply { leftMargin = Ui.dp(c, 8) })
    }

    fun setIcon(k: Ic, color: Int, sizeDp: Int = 18) {
        iv.setImageDrawable(Icons.drawable(context, k, sizeDp, color))
    }

    fun setTextColor(color: Int) { tv.setTextColor(color) }
}

package com.onestar.weaknet.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.TextView
import com.onestar.weaknet.data.Store

object Pal {
    val dark: Boolean get() = Store.dark
    val bgTop: Int get() = if (dark) 0xFF0B1426.toInt() else 0xFFF2F6FC.toInt()
    val bgBottom: Int get() = if (dark) 0xFF101D36.toInt() else 0xFFE4ECF7.toInt()
    val card: Int get() = if (dark) 0xFF152340.toInt() else 0xFFFFFFFF.toInt()
    val stroke: Int get() = if (dark) 0xFF2A3B5C.toInt() else 0xFFD3DDEC.toInt()
    val accent: Int get() = if (dark) 0xFF4DA3FF.toInt() else 0xFF1F7AE0.toInt()
    val btn: Int get() = if (dark) 0xFF5B9DB8.toInt() else 0xFF2A7DB8.toInt()
    val btnText: Int get() = if (dark) 0xFF0B1426.toInt() else 0xFFFFFFFF.toInt()
    val text: Int get() = if (dark) 0xFFFFFFFF.toInt() else 0xFF14233F.toInt()
    val sub: Int get() = if (dark) 0xFF8FA3C0.toInt() else 0xFF5C6F8C.toInt()
    val input: Int get() = if (dark) 0xFF0F1A33.toInt() else 0xFFF3F6FB.toInt()
    val ok: Int get() = if (dark) 0xFF3DDC84.toInt() else 0xFF1E9E58.toInt()
    val warn: Int get() = if (dark) 0xFFF5B642.toInt() else 0xFFC98100.toInt()
    val info: Int get() = if (dark) 0xFF35D0C0.toInt() else 0xFF0E9C8E.toInt()
    val danger: Int get() = if (dark) 0xFFFF6B6B.toInt() else 0xFFD93636.toInt()
}

object Ui {
    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun rect(c: Context, fill: Int, radius: Int, stroke: Int = 0, strokeDp: Int = 1): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(c, radius).toFloat()
            if (stroke != 0) setStroke(dp(c, strokeDp), stroke)
        }

    fun text(c: Context, s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(c).apply {
        text = s; textSize = sp; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    fun button(c: Context, s: String, primary: Boolean = true) = TextView(c).apply {
        text = s; textSize = 15f; gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (primary) Pal.btnText else Pal.text)
        background = if (primary) rect(c, Pal.btn, 26) else rect(c, Pal.card, 26, Pal.stroke)
        setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12))
    }

    fun pill(c: Context, s: String, color: Int) = TextView(c).apply {
        text = s; textSize = 12f; setTextColor(color); typeface = Typeface.DEFAULT_BOLD
        background = rect(c, 0, 14, color)
        setPadding(dp(c, 10), dp(c, 3), dp(c, 10), dp(c, 3))
    }

    fun chip(c: Context, s: String, selected: Boolean) = TextView(c).apply {
        text = s; textSize = 13f; gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (selected) Pal.accent else Pal.sub)
        background = rect(c, Pal.card, 16, if (selected) Pal.accent else Pal.stroke, if (selected) 2 else 1)
        setPadding(dp(c, 14), dp(c, 7), dp(c, 14), dp(c, 7))
    }
}

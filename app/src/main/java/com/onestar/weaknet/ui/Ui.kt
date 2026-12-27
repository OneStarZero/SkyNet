package com.onestar.weaknet.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.TextView
import com.onestar.weaknet.R

object Ui {
    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()
    fun col(c: Context, id: Int) = c.getColor(id)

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
        text = s; textSize = 16f; gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
        setTextColor(col(c, if (primary) R.color.bg_top else R.color.text_primary))
        background = if (primary) rect(c, col(c, R.color.primary_btn), 28)
        else rect(c, col(c, R.color.card), 28, col(c, R.color.card_stroke))
        setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14))
    }

    fun pill(c: Context, s: String, color: Int) = TextView(c).apply {
        text = s; textSize = 12f; setTextColor(color); typeface = Typeface.DEFAULT_BOLD
        background = rect(c, 0, 14, color)
        setPadding(dp(c, 10), dp(c, 3), dp(c, 10), dp(c, 3))
    }
}

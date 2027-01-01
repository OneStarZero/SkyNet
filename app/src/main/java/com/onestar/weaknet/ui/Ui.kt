package com.onestar.weaknet.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.onestar.weaknet.R
import com.onestar.weaknet.data.Store

object Pal {
    val dark: Boolean get() = Store.dark
    val bg: Int get() = if (dark) 0xFF0B1220.toInt() else 0xFFF3F5F9.toInt()
    val card: Int get() = if (dark) 0xFF131C2F.toInt() else 0xFFFFFFFF.toInt()
    val press: Int get() = if (dark) 0xFF1C2944.toInt() else 0xFFE8EDF5.toInt()
    val input: Int get() = if (dark) 0xFF0D1526.toInt() else 0xFFEEF1F6.toInt()
    val text: Int get() = if (dark) 0xFFE8EDF5.toInt() else 0xFF142038.toInt()
    val sub: Int get() = if (dark) 0xFF8A97AD.toInt() else 0xFF5F6F88.toInt()
    val accent: Int get() = if (dark) 0xFF4C8DFF.toInt() else 0xFF1F6FE0.toInt()
    val accentSoft: Int get() = if (dark) 0x2E4C8DFF else 0x1F1F6FE0
    val danger: Int get() = if (dark) 0xFFFF6B6B.toInt() else 0xFFD93636.toInt()
    val warn: Int get() = if (dark) 0xFFF5B642.toInt() else 0xFFC98100.toInt()
    const val white: Int = -1
}

class RowView(
    c: Context, title: String, sub: String? = null,
    leading: View? = null, trailing: View? = null, singleLine: Boolean = true
) : LinearLayout(c) {
    val titleV: TextView = Ui.text(c, title, Ui.B, Pal.text)
    val subV: TextView? = sub?.let { Ui.text(c, it, Ui.S, Pal.sub) }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 12), Ui.dp(c, 10))
        minimumHeight = Ui.dp(c, 52)
        if (singleLine) {
            titleV.maxLines = 1; titleV.ellipsize = TextUtils.TruncateAt.END
            subV?.let { it.maxLines = 1; it.ellipsize = TextUtils.TruncateAt.END }
        }
        if (leading != null) addView(leading, LayoutParams(-2, -2).apply { rightMargin = Ui.dp(c, 12) })
        val t = LinearLayout(c).apply {
            orientation = VERTICAL
            addView(titleV)
            subV?.let { addView(it) }
        }
        addView(t, LayoutParams(0, -2, 1f))
        if (trailing != null) addView(trailing, LayoutParams(-2, -2).apply { leftMargin = Ui.dp(c, 8) })
        mark(false)
    }

    fun mark(selected: Boolean) {
        background = Ui.pressable(context, if (selected) Pal.accentSoft else Color.TRANSPARENT, Pal.press, Ui.ROW_R)
        titleV.setTextColor(if (selected) Pal.accent else Pal.text)
    }

    fun setSub(s: String) { subV?.text = s }
}

object Ui {
    const val T = 20f
    const val B = 15f
    const val S = 12f
    const val CARD_R = 16
    const val ROW_R = 8
    const val BTN_R = 12
    const val PRIMARY = 0
    const val SECONDARY = 1
    const val TEXT = 2
    const val DANGER = 3

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun dlg() = if (Pal.dark) R.style.SkyDialog else R.style.SkyDialogLight

    fun go(a: Activity, i: Intent) {
        a.startActivity(i)
        a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    fun rect(c: Context, fill: Int, radius: Int): GradientDrawable = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(c, radius).toFloat()
    }

    fun pressable(c: Context, normal: Int, pressed: Int, radius: Int): StateListDrawable = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), rect(c, pressed, radius))
        addState(intArrayOf(), rect(c, normal, radius))
    }

    fun text(c: Context, s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(c).apply {
        text = s; textSize = sp; setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.NORMAL) else Typeface.DEFAULT
    }

    fun card(c: Context) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        background = rect(c, Pal.card, CARD_R)
        setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8))
    }

    fun groupTitle(c: Context, s: String) = text(c, s, S, Pal.sub).apply {
        setPadding(dp(c, 4), 0, 0, dp(c, 6))
    }

    fun action(c: Context, kind: Int, label: String, icon: Ic? = null): IconLabel {
        val fg = when (kind) {
            PRIMARY -> Pal.white
            TEXT -> Pal.accent
            DANGER -> Pal.danger
            else -> Pal.text
        }
        val fill = when (kind) {
            PRIMARY -> Pal.accent
            SECONDARY -> Pal.card
            else -> Color.TRANSPARENT
        }
        val pressed = if (kind == PRIMARY) (Pal.accent and 0x00FFFFFF) or 0xCC000000.toInt() else Pal.press
        return IconLabel(c, B).apply {
            text = label
            setTextColor(fg)
            if (icon != null) setIcon(icon, fg, 18)
            background = pressable(c, fill, pressed, BTN_R)
            isClickable = true
            setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12))
        }
    }

    fun page(a: Activity) = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(a, 16), statusBarHeight(a) + dp(a, 8), dp(a, 16), dp(a, 12))
    }

    fun header(a: Activity, title: String, trailing: View? = null) = LinearLayout(a).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val back = Icons.view(a, Ic.BACK, 24, Pal.text)
        back.setOnClickListener { a.finish() }
        addView(back, LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)))
        addView(text(a, title, T, Pal.text, true), LinearLayout.LayoutParams(0, -2, 1f))
        if (trailing != null) addView(trailing)
    }

    fun thin(v: View) {
        v.isVerticalScrollBarEnabled = true
        v.overScrollMode = View.OVER_SCROLL_NEVER
        v.scrollBarSize = dp(v.context, 3)
        if (Build.VERSION.SDK_INT >= 29) {
            v.setVerticalScrollbarThumbDrawable(rect(v.context, (Pal.sub and 0x00FFFFFF) or 0x80000000.toInt(), 2))
        }
    }

    fun withIcon(t: TextView, k: Ic, color: Int, sizeDp: Int = 18) {
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(Icons.drawable(t.context, k, sizeDp, color), null, null, null)
        t.compoundDrawablePadding = dp(t.context, 8)
    }

    fun applyWindow(a: Activity) {
        a.window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Pal.bg))
        a.window.statusBarColor = Pal.bg
        a.window.navigationBarColor = Pal.bg
        var flags = 0
        if (!Pal.dark) {
            flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            if (Build.VERSION.SDK_INT >= 26) flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        a.window.decorView.systemUiVisibility = flags
    }

    fun statusBarHeight(c: Context): Int {
        val id = c.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) c.resources.getDimensionPixelSize(id) else dp(c, 24)
    }
}

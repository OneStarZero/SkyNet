package com.onestar.weaknet.ui

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.view.Gravity
import android.content.Intent
import android.view.MotionEvent
import android.view.View
import com.onestar.weaknet.R
import android.widget.LinearLayout
import android.widget.TextView
import com.onestar.weaknet.data.Store

object Pal {
    val dark: Boolean get() = Store.dark
    val bgTop: Int get() = if (dark) 0xFF0A1222.toInt() else 0xFFF4F7FC.toInt()
    val bgBottom: Int get() = if (dark) 0xFF0E1A31.toInt() else 0xFFE9F0FA.toInt()
    val card: Int get() = if (dark) 0xFF121F3A.toInt() else 0xFFFFFFFF.toInt()
    val card2: Int get() = if (dark) 0xFF18284A.toInt() else 0xFFF0F4FA.toInt()
    val stroke: Int get() = if (dark) 0xFF24365A.toInt() else 0xFFD8E1EE.toInt()
    val accent: Int get() = if (dark) 0xFF5AA9FF.toInt() else 0xFF1F6FE0.toInt()
    val accentSoft: Int get() = if (dark) 0x265AA9FF else 0x1F1F6FE0
    val btn: Int get() = if (dark) 0xFF5B9DB8.toInt() else 0xFF2A7DB8.toInt()
    val btnText: Int get() = if (dark) 0xFF0A1222.toInt() else 0xFFFFFFFF.toInt()
    val text: Int get() = if (dark) 0xFFEAF1FF.toInt() else 0xFF14233F.toInt()
    val sub: Int get() = if (dark) 0xFF8CA0BF.toInt() else 0xFF5C6F8C.toInt()
    val input: Int get() = if (dark) 0xFF0D1830.toInt() else 0xFFF3F6FB.toInt()
    val ok: Int get() = if (dark) 0xFF43D98C.toInt() else 0xFF1E9E58.toInt()
    val warn: Int get() = if (dark) 0xFFF5B642.toInt() else 0xFFC98100.toInt()
    val info: Int get() = if (dark) 0xFF35D0C0.toInt() else 0xFF0E9C8E.toInt()
    val danger: Int get() = if (dark) 0xFFFF6B6B.toInt() else 0xFFD93636.toInt()
    val startA: Int get() = if (dark) 0xFF4DA3FF.toInt() else 0xFF1F6FE0.toInt()
    val startB: Int get() = if (dark) 0xFF35D0C0.toInt() else 0xFF14A7B8.toInt()
    val stopA: Int get() = if (dark) 0xFFFF7A7A.toInt() else 0xFFE04848.toInt()
    val stopB: Int get() = if (dark) 0xFFFFA05A.toInt() else 0xFFF08A3C.toInt()
}

object Ui {
    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun dlg() = if (Pal.dark) R.style.SkyDialog else R.style.SkyDialogLight

    fun go(a: Activity, i: Intent) {
        a.startActivity(i)
        a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    fun press(v: View) {
        v.setOnTouchListener { view, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
            }
            false
        }
    }

    fun pop(v: View) {
        v.animate().scaleX(1.04f).scaleY(1.04f).setDuration(110).withEndAction {
            v.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
        }.start()
    }

    fun enter(v: View, index: Int) {
        v.alpha = 0f
        v.translationY = 16f * v.resources.displayMetrics.density
        v.animate().alpha(1f).translationY(0f).setStartDelay(minOf(index, 12) * 35L).setDuration(260).start()
    }

    fun fadeIn(v: View) {
        v.alpha = 0f
        v.animate().alpha(1f).setDuration(240).start()
    }

    fun withIcon(t: TextView, k: Ic, color: Int, sizeDp: Int = 18) {
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(Icons.drawable(t.context, k, sizeDp, color), null, null, null)
        t.compoundDrawablePadding = dp(t.context, 8)
    }

    fun iconButton(c: Context, k: Ic, s: String, primary: Boolean = false, color: Int = if (primary) Pal.btnText else Pal.text) =
        IconLabel(c).apply {
            text = s; setTextColor(color); setIcon(k, color)
            background = if (primary) rect(c, Pal.btn, 24) else rect(c, Pal.card, 24, Pal.stroke)
            setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10))
        }

    fun iconPill(c: Context, k: Ic, s: String, color: Int) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = rect(c, 0, 14, color)
        setPadding(dp(c, 9), dp(c, 4), dp(c, 12), dp(c, 4))
        addView(Icons.view(c, k, 14, color))
        addView(TextView(c).apply {
            text = s; textSize = 12f; setTextColor(color); typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(c, 4), 0, 0, 0)
        })
    }

    fun rect(c: Context, fill: Int, radius: Int, stroke: Int = 0, strokeDp: Int = 1): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(c, radius).toFloat()
            if (stroke != 0) setStroke(dp(c, strokeDp), stroke)
        }

    fun circle(c: Context, a: Int, b: Int): LayerDrawable {
        val ring = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor((a and 0x00FFFFFF) or 0x33000000) }
        val core = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(a, b)).apply { shape = GradientDrawable.OVAL }
        val ld = LayerDrawable(arrayOf(ring, core))
        val i = dp(c, 5)
        ld.setLayerInset(1, i, i, i, i)
        return ld
    }

    fun applyWindow(a: Activity) {
        a.window.setBackgroundDrawable(GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Pal.bgTop, Pal.bgBottom)))
        a.window.statusBarColor = Pal.bgTop
        a.window.navigationBarColor = Pal.bgBottom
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

    fun text(c: Context, s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(c).apply {
        text = s; textSize = sp; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    fun button(c: Context, s: String, primary: Boolean = true) = TextView(c).apply {
        text = s; textSize = 14f; gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (primary) Pal.btnText else Pal.text)
        background = if (primary) rect(c, Pal.btn, 24) else rect(c, Pal.card, 24, Pal.stroke)
        setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10))
    }

    fun pill(c: Context, s: String, color: Int) = TextView(c).apply {
        text = s; textSize = 12f; setTextColor(color); typeface = Typeface.DEFAULT_BOLD
        background = rect(c, 0, 14, color)
        setPadding(dp(c, 10), dp(c, 3), dp(c, 10), dp(c, 3))
    }

    fun chip(c: Context, s: String, selected: Boolean, small: Boolean = false) = TextView(c).apply {
        text = s; textSize = if (small) 12f else 13f; gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(c, if (small) 10 else 14), dp(c, if (small) 5 else 7), dp(c, if (small) 10 else 14), dp(c, if (small) 5 else 7))
        style(c, this, selected)
    }

    fun style(c: Context, t: TextView, selected: Boolean) {
        t.setTextColor(if (selected) Pal.accent else Pal.sub)
        t.background = rect(c, if (selected) Pal.accentSoft else Pal.card2, 14, if (selected) Pal.accent else Pal.stroke, 1)
    }
}

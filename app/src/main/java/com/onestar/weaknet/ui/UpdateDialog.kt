package com.onestar.weaknet.update

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.LinearLayout
import android.widget.ScrollView
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.ui.Pal
import com.onestar.weaknet.ui.Ui

object UpdateDialog {

    private class MaxScroll(c: Context, private val maxH: Int) : ScrollView(c) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST))
        }
    }

    private fun plain(s: String): String = s.lines().joinToString("\n") { l ->
        l.trimEnd()
            .replace(Regex("^#{1,6}\\s*"), "")
            .replace("**", "")
            .replace("`", "")
            .replace(Regex("\\[([^\\]]+)\\]\\([^)]*\\)"), "$1")
    }.replace(Regex("\n{3,}"), "\n\n").trim()

    fun show(a: Activity, info: UpdateInfo) {
        val dp = { v: Int -> Ui.dp(a, v) }
        val root = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(14))
        }
        root.addView(Ui.text(a, "发现新版本 ${info.latestTag}", 17f, Pal.text, true))
        root.addView(Ui.text(a, "当前版本 ${info.currentVersion}", 12f, Pal.sub),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2) })

        val box = MaxScroll(a, dp(240)).apply {
            background = Ui.rect(a, Pal.input, 12, Pal.stroke)
            isVerticalScrollBarEnabled = true
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        box.addView(Ui.text(a, plain(info.releaseNotes).ifBlank { "暂无更新说明" }, 13f, Pal.text).apply {
            setLineSpacing(0f, 1.15f)
        })
        root.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        val ignore = Ui.button(a, "忽略", false)
        val update = Ui.button(a, "更新", true)
        val row = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(ignore, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(update, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(10) })
        root.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        val d = AlertDialog.Builder(a, Ui.dlg()).setView(root).create()
        d.setCanceledOnTouchOutside(false)
        ignore.setOnClickListener {
            Store.ignoredVersion = info.latestTag
            d.dismiss()
        }
        update.setOnClickListener {
            d.dismiss()
            a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl)))
        }
        Ui.press(ignore); Ui.press(update)
        d.show()
    }
}

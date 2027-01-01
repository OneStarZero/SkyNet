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
            setPadding(dp(16), dp(16), dp(16), dp(12))
        }
        root.addView(Ui.text(a, "发现新版本 ${info.latestTag}", Ui.T, Pal.text, true))
        root.addView(Ui.text(a, "当前版本 ${info.currentVersion}", Ui.S, Pal.sub),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2) })

        val box = MaxScroll(a, dp(240)).apply {
            background = Ui.rect(a, Pal.input, Ui.ROW_R)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            Ui.thin(this)
        }
        box.addView(Ui.text(a, plain(info.releaseNotes).ifBlank { "暂无更新说明" }, Ui.B, Pal.text).apply {
            setLineSpacing(0f, 1.2f)
        })
        root.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        val ignore = Ui.action(a, Ui.TEXT, "忽略此版本")
        val go = Ui.action(a, Ui.PRIMARY, "前往下载")
        val row = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(ignore, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(go, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) })
        root.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        val d = AlertDialog.Builder(a, Ui.dlg()).setView(root).create()
        d.setCanceledOnTouchOutside(false)
        ignore.setOnClickListener {
            Store.ignoredVersion = info.latestTag
            d.dismiss()
        }
        go.setOnClickListener {
            d.dismiss()
            a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl)))
        }
        d.show()
    }
}

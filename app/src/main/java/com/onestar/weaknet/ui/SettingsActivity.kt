package com.onestar.weaknet.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.Toast
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.net.State
import com.onestar.weaknet.update.UpdateChecker
import com.onestar.weaknet.update.UpdateDialog
import com.onestar.weaknet.update.UpdateResult

class SettingsActivity : Activity() {
    private var updateRow: RowView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Ui.applyWindow(this)
        setContentView(build())
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun dp(v: Int) = Ui.dp(this, v)
    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

    private fun sw(on: Boolean, onChange: (Boolean) -> Unit): Switch = Switch(this).apply {
        isChecked = on
        isClickable = false
        isFocusable = false
        val st = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(st, intArrayOf(Pal.accent, Pal.sub))
        trackTintList = ColorStateList(st, intArrayOf((Pal.accent and 0x00FFFFFF) or 0x66000000, Pal.press))
        setOnCheckedChangeListener { _, c -> onChange(c) }
    }

    private fun toggleRow(title: String, sub: String?, on: Boolean, onChange: (Boolean) -> Unit): RowView {
        val s = sw(on, onChange)
        val r = RowView(this, title, sub, null, s, false)
        r.setOnClickListener { s.toggle() }
        return r
    }

    private fun clickRow(title: String, sub: String?, onClick: () -> Unit): RowView {
        val r = RowView(this, title, sub, null, null, false)
        r.setOnClickListener { onClick() }
        return r
    }

    private fun group(title: String, vararg rows: View): LinearLayout {
        val g = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        g.addView(Ui.groupTitle(this, title))
        val card = Ui.card(this)
        for (r in rows) card.addView(r)
        g.addView(card)
        return g
    }

    private fun build(): View {
        val root = Ui.page(this)
        root.addView(Ui.header(this, "设置"))

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val ver = UpdateChecker.version(this)
        val pcapDir = externalCacheDir?.absolutePath ?: "Android/data/$packageName/cache"

        col.addView(group("外观",
            toggleRow("深色模式", null, Store.dark) { c ->
                Store.dark = c
                Ui.applyWindow(this)
                setContentView(build())
            }
        ))

        col.addView(group("测试",
            toggleRow("控制悬浮窗", "可暂停限制、切换配置", Store.overlayOn) { Store.overlayOn = it; liveService(OverlayService::class.java, it) },
            toggleRow("信息悬浮窗", "显示速率、丢包数和当前参数", Store.infoOn) { Store.infoOn = it; liveService(InfoOverlayService::class.java, it) },
            toggleRow("网络抓包", "pcap 保存到 $pcapDir", Store.pcapOn) { Store.pcapOn = it; if (State.running) State.setPcap(it, externalCacheDir) },
            clickRow("IP 列表", "只对列表内的 IP 生效,留空为全部") { ipDialog() }
        ), lp(-1, -2).apply { topMargin = dp(16) })

        updateRow = clickRow("检查更新", "当前版本 $ver") { checkUpdate(ver) }
        col.addView(group("关于",
            updateRow!!,
            toggleRow("启动时检查更新", null, Store.autoUpdate) { Store.autoUpdate = it },
            clickRow("项目地址", "github.com/${UpdateChecker.REPO}") {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.REPO_URL)))
            },
            RowView(this, "开源许可", "MIT,版权所有 2026 OneStarZero", null, null, false)
        ), lp(-1, -2).apply { topMargin = dp(16) })

        val sv = ScrollView(this).apply { Ui.thin(this); addView(col) }
        root.addView(sv, lp(-1, 0, 1f).apply { topMargin = dp(8) })
        return root
    }

    private fun liveService(cls: Class<*>, on: Boolean) {
        if (!State.running) return
        if (on) {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "需要先授予悬浮窗权限", Toast.LENGTH_SHORT).show()
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                return
            }
            startService(Intent(this, cls))
        } else stopService(Intent(this, cls))
    }

    private fun ipDialog() {
        val et = EditText(this).apply {
            setText(Store.ips); setTextColor(Pal.text); setHintTextColor(Pal.sub)
            hint = "例如 1.2.3.4|10.0.0.0/8"
            textSize = Ui.B
            background = Ui.rect(this@SettingsActivity, Pal.input, Ui.ROW_R)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val box = LinearLayout(this).apply {
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(et, lp(-1, -2))
        }
        AlertDialog.Builder(this, Ui.dlg()).setTitle("IP 列表").setView(box)
            .setPositiveButton("保存") { _, _ ->
                Store.ips = et.text.toString().trim()
                State.shaper.setIps(Store.ips)
                State.notifyChanged()
            }
            .setNegativeButton("取消", null).show()
    }

    private fun checkUpdate(ver: String) {
        updateRow?.setSub("正在检查")
        Thread {
            val r = UpdateChecker.check(ver)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                updateRow?.setSub("当前版本 $ver")
                when (r) {
                    is UpdateResult.Success ->
                        if (r.info.hasUpdate) UpdateDialog.show(this, r.info)
                        else Toast.makeText(this, "已是最新版本", Toast.LENGTH_SHORT).show()
                    is UpdateResult.Error ->
                        Toast.makeText(this, "检查失败:${r.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }
}

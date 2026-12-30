package com.onestar.weaknet.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import android.view.Gravity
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Ui.applyWindow(this)
        val v = build()
        setContentView(v)
        Ui.fadeIn(v)
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun dp(v: Int) = Ui.dp(this, v)
    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

    private fun sw(on: Boolean, onChange: (Boolean) -> Unit): Switch = Switch(this).apply {
        isChecked = on
        val st = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(st, intArrayOf(Pal.accent, Pal.sub))
        trackTintList = ColorStateList(st, intArrayOf((Pal.accent and 0x00FFFFFF) or 0x66000000, Pal.stroke))
        setOnCheckedChangeListener { _, c -> onChange(c) }
    }

    private fun row(title: String, sub: String?, right: View?, click: (() -> Unit)?): View {
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        t.addView(Ui.text(this, title, 16f, Pal.text, true))
        if (sub != null) t.addView(Ui.text(this, sub, 12f, Pal.sub).apply { setPadding(0, dp(2), 0, 0) })
        r.addView(t, lp(0, -2, 1f))
        if (right != null) r.addView(right, lp(-2, -2).apply { leftMargin = dp(12) })
        if (click != null) { r.setOnClickListener { click() }; Ui.press(r) }
        return r
    }

    private fun card(vararg rows: View): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rect(this@SettingsActivity, Pal.card, 18, Pal.stroke)
        }
        for ((i, r) in rows.withIndex()) {
            if (i > 0) c.addView(View(this).apply { setBackgroundColor(Pal.stroke) }, lp(-1, 1).apply { leftMargin = dp(16) })
            c.addView(r)
        }
        return c
    }

    private fun section(t: String): View = Ui.text(this, t, 13f, Pal.accent, true).apply {
        setPadding(dp(6), dp(18), 0, dp(8))
    }

    private fun build(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), Ui.statusBarHeight(this@SettingsActivity) + dp(6), dp(14), dp(10))
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val back = Icons.view(this, Ic.BACK, 24, Pal.text).apply { setPadding(dp(4), dp(6), dp(16), dp(6)) }
        back.setOnClickListener { finish() }
        bar.addView(back)
        bar.addView(Ui.text(this, "设置", 22f, Pal.text, true))
        root.addView(bar)

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val ver = UpdateChecker.version(this)
        val pcapDir = externalCacheDir?.absolutePath ?: "Android/data/$packageName/cache"

        col.addView(section("外观"))
        col.addView(card(row("深色模式", "默认开启,关闭则使用浅色", sw(Store.dark) { c ->
            Store.dark = c
            Ui.applyWindow(this)
            val nv = build()
            setContentView(nv)
            Ui.fadeIn(nv)
        }, null)))

        col.addView(section("测试"))
        col.addView(card(
            row("控制悬浮窗", "显示可暂停、切换模板的悬浮窗,开关实时生效", sw(Store.overlayOn) { Store.overlayOn = it; liveService(OverlayService::class.java, it) }, null),
            row("信息悬浮窗", "实时显示当前模板参数、速率和丢弃包数", sw(Store.infoOn) { Store.infoOn = it; liveService(InfoOverlayService::class.java, it) }, null),
            row("网络抓包", "保存为 pcap:$pcapDir\n可能影响性能,不需要请关闭", sw(Store.pcapOn) { Store.pcapOn = it; if (State.running) State.setPcap(it, externalCacheDir) }, null),
            row("IP 列表", "仅对列表内的 IP 生效,留空为全部", Icons.view(this, Ic.CHEVRON, 18, Pal.sub)) { ipDialog() }
        ))

        col.addView(section("关于"))
        col.addView(card(
            row("检查更新", "当前版本 $ver", Icons.view(this, Ic.CHEVRON, 18, Pal.sub)) { checkUpdate() },
            row("启动时检查更新", "打开应用时自动检查,有新版本时弹窗提示", sw(Store.autoUpdate) { Store.autoUpdate = it }, null),
            row("项目地址", "github.com/${UpdateChecker.REPO}", Icons.view(this, Ic.OPEN, 18, Pal.sub)) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.REPO_URL)))
            },
            row("版本", "v$ver", null, null),
            row("版权与许可", "© 2026 OneStarZero · MIT", null, null)
        ))

        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        sv.addView(col)
        root.addView(sv, lp(-1, 0, 1f))
        return root
    }

    private fun liveService(cls: Class<*>, on: Boolean) {
        if (!State.running) return
        if (on) {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "请先授予悬浮窗权限", Toast.LENGTH_SHORT).show()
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
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }
        AlertDialog.Builder(this, Ui.dlg()).setTitle("IP 列表").setView(et)
            .setPositiveButton("保存") { _, _ ->
                Store.ips = et.text.toString().trim()
                State.shaper.setIps(Store.ips)
                State.notifyChanged()
            }
            .setNegativeButton("取消", null).show()
    }

    private fun checkUpdate() {
        Toast.makeText(this, "正在检查更新…", Toast.LENGTH_SHORT).show()
        Thread {
            val r = UpdateChecker.check(UpdateChecker.version(this))
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                when (r) {
                    is UpdateResult.Success ->
                        if (r.info.hasUpdate) UpdateDialog.show(this, r.info)
                        else Toast.makeText(this, "已是最新版本 ${r.info.currentVersion}", Toast.LENGTH_SHORT).show()
                    is UpdateResult.Error ->
                        Toast.makeText(this, "检查失败:${r.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }
}

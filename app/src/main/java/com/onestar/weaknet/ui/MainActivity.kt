package com.onestar.weaknet.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.onestar.weaknet.R
import com.onestar.weaknet.data.Profile
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.net.State
import com.onestar.weaknet.net.WeakVpnService

class MainActivity : Activity() {
    private val REQ_VPN = 1001
    private lateinit var appLabel: TextView
    private lateinit var permPill: LinearLayout
    private lateinit var listBox: LinearLayout
    private lateinit var startBtn: TextView
    private lateinit var openBtn: TextView
    private lateinit var pauseBtn: TextView
    private val listener: () -> Unit = { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        setContentView(build())
        refresh()
    }

    override fun onStart() { super.onStart(); State.listeners.add(listener); refresh() }
    override fun onStop() { super.onStop(); State.listeners.remove(listener) }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = Ui.rect(this@MainActivity, Ui.col(this@MainActivity, R.color.card), 22, Ui.col(this@MainActivity, R.color.card_stroke))
        setPadding(Ui.dp(this@MainActivity, 18), Ui.dp(this@MainActivity, 16), Ui.dp(this@MainActivity, 18), Ui.dp(this@MainActivity, 16))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = Ui.dp(this@MainActivity, 12) }
    }

    private fun section(title: String): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@MainActivity, 14); bottomMargin = Ui.dp(this@MainActivity, 10) }
        }
        val bar = View(this).apply {
            background = Ui.rect(this@MainActivity, Ui.col(this@MainActivity, R.color.accent), 2)
            layoutParams = LinearLayout.LayoutParams(Ui.dp(this@MainActivity, 4), Ui.dp(this@MainActivity, 18)).apply { rightMargin = Ui.dp(this@MainActivity, 10) }
        }
        row.addView(bar)
        row.addView(Ui.text(this, title, 18f, Ui.col(this, R.color.text_primary), true))
        return row
    }

    private fun build(): View {
        val sbId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val sb = if (sbId > 0) resources.getDimensionPixelSize(sbId) else Ui.dp(this, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(this@MainActivity, 18), sb + Ui.dp(this@MainActivity, 12), Ui.dp(this@MainActivity, 18), Ui.dp(this@MainActivity, 32))
        }
        root.addView(Ui.text(this, "SkyNetwork", 28f, Ui.col(this, R.color.text_primary), true))
        root.addView(Ui.text(this, "弱网模拟 · 本地 VPN", 13f, Ui.col(this, R.color.text_secondary)))

        root.addView(section("被测应用"))
        val c1 = card()
        appLabel = Ui.text(this, "", 16f, Ui.col(this, R.color.text_primary), true)
        c1.addView(appLabel)
        val pick = Ui.button(this, "选择应用", false)
        pick.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@MainActivity, 12) }
        pick.setOnClickListener { pickApp() }
        c1.addView(pick)
        root.addView(c1)

        root.addView(section("权限"))
        val c2 = card()
        permPill = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        c2.addView(permPill)
        root.addView(c2)

        root.addView(section("网络模板"))
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listBox)

        root.addView(section("控制"))
        startBtn = Ui.button(this, "开始测试")
        startBtn.setOnClickListener { toggle() }
        root.addView(startBtn)
        openBtn = Ui.button(this, "打开被测应用", false)
        openBtn.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@MainActivity, 10) }
        openBtn.setOnClickListener {
            Store.targetPkg?.let { p -> packageManager.getLaunchIntentForPackage(p)?.let { startActivity(it) } }
        }
        root.addView(openBtn)
        pauseBtn = Ui.button(this, "暂停整形", false)
        pauseBtn.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@MainActivity, 10) }
        pauseBtn.setOnClickListener { State.shaper.paused = !State.shaper.paused; State.notifyChanged() }
        root.addView(pauseBtn)

        return ScrollView(this).apply { addView(root) }
    }

    private fun refresh() {
        val pkg = Store.targetPkg
        appLabel.text = if (pkg == null) "未选择" else {
            try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() + "\n" + pkg } catch (e: Exception) { pkg }
        }
        permPill.removeAllViews()
        val ok = Settings.canDrawOverlays(this)
        permPill.addView(Ui.text(this, "悬浮窗权限", 16f, Ui.col(this, R.color.text_primary), true).apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        val pill = Ui.pill(this, if (ok) "已授权" else "未授权", Ui.col(this, if (ok) R.color.ok else R.color.warn))
        if (!ok) pill.setOnClickListener { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        permPill.addView(pill)

        listBox.removeAllViews()
        for (p in Store.profiles()) listBox.addView(profileRow(p))

        startBtn.text = if (State.running) "停止测试" else "开始测试"
        openBtn.visibility = if (State.running && pkg != null) View.VISIBLE else View.GONE
        pauseBtn.visibility = if (State.running) View.VISIBLE else View.GONE
        pauseBtn.text = if (State.shaper.paused) "继续整形" else "暂停整形"
    }

    private fun profileRow(p: Profile): View {
        val sel = p.id == Store.selectedId
        val c = card()
        c.background = Ui.rect(this, Ui.col(this, R.color.card), 22,
            Ui.col(this, if (sel) R.color.accent else R.color.card_stroke), if (sel) 2 else 1)
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(Ui.text(this, p.name, 16f, Ui.col(this, R.color.text_primary), true).apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        if (p.id == "custom") {
            val edit = Ui.pill(this, "编辑", Ui.col(this, R.color.info))
            edit.setOnClickListener { editCustom() }
            top.addView(edit)
        }
        if (sel) top.addView(Ui.pill(this, "当前", Ui.col(this, R.color.ok)).apply {
            (layoutParams as? LinearLayout.LayoutParams)?.leftMargin = Ui.dp(this@MainActivity, 8)
        })
        c.addView(top)
        c.addView(Ui.text(this, p.summary(), 13f, Ui.col(this, R.color.text_secondary)))
        c.setOnClickListener { selectProfile(p) }
        return c
    }

    private fun selectProfile(p: Profile) {
        Store.selectedId = p.id
        if (State.running) State.shaper.setProfile(p)
        State.notifyChanged()
        refresh()
    }

    private fun pickApp() {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(i, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { it.loadLabel(packageManager).toString() to it.activityInfo.packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
        AlertDialog.Builder(this, R.style.SkyDialog)
            .setTitle("选择被测应用")
            .setItems(apps.map { it.first }.toTypedArray()) { _, w ->
                Store.targetPkg = apps[w].second
                if (State.running) Toast.makeText(this, "重新开始测试后生效", Toast.LENGTH_SHORT).show()
                refresh()
            }.show()
    }

    private fun editCustom() {
        val cur = Store.custom()
        val fields = listOf(
            "上行延迟 ms" to cur.delayUp, "下行延迟 ms" to cur.delayDown, "抖动 ±ms" to cur.jitter,
            "上行丢包 %" to cur.lossUp, "下行丢包 %" to cur.lossDown,
            "上行限速 kbps(0不限)" to cur.bwUp, "下行限速 kbps(0不限)" to cur.bwDown,
            "通网时长 ms(0关闭)" to cur.cutOn, "断网时长 ms" to cur.cutOff
        )
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(Ui.dp(this@MainActivity, 20), Ui.dp(this@MainActivity, 8), Ui.dp(this@MainActivity, 20), 0) }
        val edits = fields.map { (label, v) ->
            box.addView(Ui.text(this, label, 12f, Ui.col(this, R.color.text_secondary)))
            EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                setText(v.toString()); setTextColor(Ui.col(this@MainActivity, R.color.text_primary))
                box.addView(this)
            }
        }
        AlertDialog.Builder(this, R.style.SkyDialog)
            .setTitle("自定义模板")
            .setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("保存") { _, _ ->
                val n = edits.map { (it.text.toString().toIntOrNull() ?: 0).coerceIn(0, 600000) }
                val p = Profile("custom", "自定义", n[0], n[1], n[2], n[3].coerceAtMost(100), n[4].coerceAtMost(100), n[5], n[6], n[7], n[8])
                Store.saveCustom(p)
                selectProfile(p)
            }.setNegativeButton("取消", null).show()
    }

    private fun toggle() {
        if (State.running) {
            startService(Intent(this, WeakVpnService::class.java).setAction(WeakVpnService.ACTION_STOP))
            return
        }
        if (Store.targetPkg == null) { Toast.makeText(this, "请先选择被测应用", Toast.LENGTH_SHORT).show(); return }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "请先授予悬浮窗权限", Toast.LENGTH_SHORT).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        val i = VpnService.prepare(this)
        if (i != null) startActivityForResult(i, REQ_VPN) else launch()
    }

    private fun launch() {
        startService(Intent(this, WeakVpnService::class.java).setAction(WeakVpnService.ACTION_START))
        startService(Intent(this, OverlayService::class.java))
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VPN && resultCode == RESULT_OK) launch()
    }
}

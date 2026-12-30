package com.onestar.weaknet.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.onestar.weaknet.R
import com.onestar.weaknet.data.Profile
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.net.State
import com.onestar.weaknet.net.WeakVpnService

class MainActivity : Activity() {
    private val REQ_VPN = 1001
    private var suppress = false
    private var protoBits = 15
    private val cells = ArrayList<EditText>()
    private val protoChips = ArrayList<TextView>()
    private lateinit var strip: LinearLayout
    private lateinit var appLabel: TextView
    private lateinit var themeBtn: TextView
    private lateinit var overlayChip: TextView
    private lateinit var ipEdit: EditText
    private lateinit var startBtn: TextView
    private lateinit var openBtn: TextView
    private lateinit var pauseBtn: TextView
    private val listener: () -> Unit = { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        rebuild()
    }

    private fun rebuild() {
        applyWindow()
        setContentView(build())
        fill(Store.current())
        refresh()
    }

    private fun applyWindow() {
        window.setBackgroundDrawable(GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Pal.bgTop, Pal.bgBottom)))
        window.statusBarColor = Pal.bgTop
        window.navigationBarColor = Pal.bgBottom
        var flags = 0
        if (!Pal.dark) {
            flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            if (Build.VERSION.SDK_INT >= 26) flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        window.decorView.systemUiVisibility = flags
    }

    override fun onStart() { super.onStart(); State.listeners.add(listener); refresh() }
    override fun onStop() { super.onStop(); State.listeners.remove(listener) }

    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
    private fun dp(v: Int) = Ui.dp(this, v)

    private fun build(): View {
        cells.clear(); protoChips.clear()
        val sbId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val sb = if (sbId > 0) resources.getDimensionPixelSize(sbId) else dp(24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), sb + dp(6), dp(14), dp(10))
        }

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(Ui.text(this, "SkyNetwork", 24f, Pal.text, true), lp(0, -2, 1f))
        themeBtn = Ui.pill(this, "", Pal.accent)
        themeBtn.setOnClickListener { Store.dark = !Store.dark; rebuild() }
        head.addView(themeBtn)
        root.addView(head)

        val appRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = Ui.rect(this@MainActivity, Pal.card, 16, Pal.stroke)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        appLabel = Ui.text(this, "", 13f, Pal.text, true).apply { maxLines = 2 }
        appRow.addView(appLabel, lp(0, -2, 1f))
        val pick = Ui.pill(this, "选择应用", Pal.info)
        pick.setOnClickListener { pickApps() }
        appRow.addView(pick)
        root.addView(appRow, lp(-1, -2).apply { topMargin = dp(8) })

        strip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val hs = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(strip) }
        root.addView(hs, lp(-1, -2).apply { topMargin = dp(8) })

        val params = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rect(this@MainActivity, Pal.card, 18, Pal.stroke)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val hdr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        hdr.addView(Ui.text(this, "参数", 12f, Pal.sub, true), lp(0, -2, 1.2f))
        hdr.addView(Ui.text(this, "上行", 12f, Pal.sub, true).apply { gravity = Gravity.CENTER }, lp(0, -2, 1f))
        hdr.addView(Ui.text(this, "下行", 12f, Pal.sub, true).apply { gravity = Gravity.CENTER }, lp(0, -2, 1f))
        params.addView(hdr)
        val labels = listOf("带宽 kbps", "延时 ms", "抖动 ±ms", "随机丢包 %", "连续放行 ms", "连续丢包 ms", "突发发送 ms")
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { onEdit() }
        }
        for (r in labels.indices) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(Ui.text(this, labels[r], 13f, Pal.text), lp(0, -2, 1.2f))
            for (k in 0..1) {
                val e = EditText(this).apply {
                    inputType = InputType.TYPE_CLASS_NUMBER
                    setSingleLine(true); textSize = 14f; gravity = Gravity.CENTER
                    setTextColor(Pal.text); setHintTextColor(Pal.sub); hint = "0"
                    background = Ui.rect(this@MainActivity, Pal.input, 10, Pal.stroke)
                    setPadding(dp(4), 0, dp(4), 0)
                    minimumHeight = 0; minHeight = 0
                    includeFontPadding = false
                    addTextChangedListener(watcher)
                }
                cells.add(e)
                row.addView(e, lp(0, -1, 1f).apply { leftMargin = dp(4); topMargin = dp(3); bottomMargin = dp(3) })
            }
            params.addView(row, lp(-1, 0, 1f))
        }
        root.addView(params, lp(-1, 0, 1f).apply { topMargin = dp(8) })

        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        chips.addView(Ui.text(this, "协议", 13f, Pal.sub, true).apply { setPadding(0, 0, dp(8), 0) })
        val names = listOf("TCP" to 1, "UDP" to 2, "DNS" to 4)
        for ((n, bit) in names) {
            val c = Ui.chip(this, n, false)
            c.setOnClickListener { protoBits = protoBits xor bit; styleProto(); onEdit() }
            protoChips.add(c)
            chips.addView(c, lp(-2, -2).apply { rightMargin = dp(6) })
        }
        overlayChip = Ui.chip(this, "悬浮窗", false)
        overlayChip.setOnClickListener { toggleOverlay() }
        chips.addView(View(this), lp(0, 1, 1f))
        chips.addView(overlayChip)
        root.addView(chips, lp(-1, -2).apply { topMargin = dp(8) })

        ipEdit = EditText(this).apply {
            setSingleLine(true); textSize = 13f
            hint = "IP 列表,用 | 分隔(留空=全部),支持 1.2.3.0/24"
            setTextColor(Pal.text); setHintTextColor(Pal.sub)
            background = Ui.rect(this@MainActivity, Pal.input, 12, Pal.stroke)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setText(Store.ips)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    Store.ips = s?.toString() ?: ""
                    State.shaper.setIps(Store.ips)
                }
            })
        }
        root.addView(ipEdit, lp(-1, -2).apply { topMargin = dp(8) })

        val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        startBtn = Ui.button(this, "开始测试")
        startBtn.setOnClickListener { toggle() }
        openBtn = Ui.button(this, "打开应用", false)
        openBtn.setOnClickListener { openTarget() }
        pauseBtn = Ui.button(this, "暂停", false)
        pauseBtn.setOnClickListener { State.shaper.paused = !State.shaper.paused; State.notifyChanged() }
        btns.addView(startBtn, lp(0, -2, 2f))
        btns.addView(openBtn, lp(0, -2, 1.3f).apply { leftMargin = dp(8) })
        btns.addView(pauseBtn, lp(0, -2, 1f).apply { leftMargin = dp(8) })
        root.addView(btns, lp(-1, -2).apply { topMargin = dp(10) })
        return root
    }

    private fun styleProto() {
        val bits = listOf(1, 2, 4)
        for (i in protoChips.indices) {
            val sel = (protoBits and bits[i]) != 0
            protoChips[i].setTextColor(if (sel) Pal.accent else Pal.sub)
            protoChips[i].background = Ui.rect(this, Pal.card, 16, if (sel) Pal.accent else Pal.stroke, if (sel) 2 else 1)
        }
    }

    private fun fill(p: Profile) {
        suppress = true
        val a = p.toArray()
        for (i in cells.indices) cells[i].setText(if (a[i] == 0) "" else a[i].toString())
        protoBits = p.protocol
        styleProto()
        suppress = false
    }

    private fun collect(): Profile {
        val a = IntArray(14) { (cells[it].text.toString().toIntOrNull() ?: 0).coerceIn(0, 10_000_000) }
        a[6] = a[6].coerceAtMost(100); a[7] = a[7].coerceAtMost(100)
        return Profile.fromArray("custom", "自定义", a, protoBits)
    }

    private fun onEdit() {
        if (suppress) return
        val p = collect()
        Store.saveCustom(p)
        Store.selectedId = "custom"
        if (State.running) State.shaper.setProfile(p)
        refresh()
    }

    private fun selectPreset(p: Profile) {
        Store.selectedId = p.id
        fill(p)
        if (State.running) State.shaper.setProfile(p)
        State.notifyChanged()
        refresh()
    }

    private fun labelOf(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    private fun refresh() {
        val l = Store.pkgList()
        appLabel.text = if (l.isEmpty()) "全局(所有应用)" else l.joinToString("、") { labelOf(it) }
        themeBtn.text = if (Pal.dark) "☾ 深色" else "☀ 浅色"
        themeBtn.setTextColor(Pal.accent)
        val ov = Store.overlayOn
        overlayChip.setTextColor(if (ov) Pal.ok else Pal.sub)
        overlayChip.background = Ui.rect(this, Pal.card, 16, if (ov) Pal.ok else Pal.stroke, if (ov) 2 else 1)
        strip.removeAllViews()
        for (p in Store.profiles()) {
            val c = Ui.chip(this, p.name, p.id == Store.selectedId)
            c.setOnClickListener { selectPreset(p) }
            strip.addView(c, lp(-2, -2).apply { rightMargin = dp(6) })
        }
        startBtn.text = if (State.running) "停止测试" else "开始测试"
        openBtn.visibility = if (State.running && l.isNotEmpty()) View.VISIBLE else View.GONE
        pauseBtn.visibility = if (State.running) View.VISIBLE else View.GONE
        pauseBtn.text = if (State.shaper.paused) "继续" else "暂停"
    }

    private fun pickApps() {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(i, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { it.loadLabel(packageManager).toString() to it.activityInfo.packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
        val cur = Store.pkgList()
        val checked = BooleanArray(apps.size) { apps[it].second in cur }
        AlertDialog.Builder(this, dlg())
            .setTitle("选择被测应用(不选=全局)")
            .setMultiChoiceItems(apps.map { it.first }.toTypedArray(), checked) { _, w, c -> checked[w] = c }
            .setPositiveButton("确定") { _, _ ->
                Store.pkgs = apps.indices.filter { checked[it] }.joinToString("|") { apps[it].second }
                if (State.running) Toast.makeText(this, "重新开始测试后生效", Toast.LENGTH_SHORT).show()
                refresh()
            }
            .setNeutralButton("清空") { _, _ -> Store.pkgs = ""; refresh() }
            .setNegativeButton("取消", null).show()
    }

    private fun dlg() = if (Pal.dark) R.style.SkyDialog else R.style.SkyDialogLight

    private fun openTarget() {
        val l = Store.pkgList()
        if (l.size == 1) packageManager.getLaunchIntentForPackage(l[0])?.let { startActivity(it) }
        else if (l.size > 1) {
            AlertDialog.Builder(this, dlg()).setTitle("打开应用")
                .setItems(l.map { labelOf(it) }.toTypedArray()) { _, w ->
                    packageManager.getLaunchIntentForPackage(l[w])?.let { startActivity(it) }
                }.show()
        }
    }

    private fun toggleOverlay() {
        Store.overlayOn = !Store.overlayOn
        if (State.running) {
            if (Store.overlayOn) {
                if (Settings.canDrawOverlays(this)) startService(Intent(this, OverlayService::class.java))
                else askOverlay()
            } else stopService(Intent(this, OverlayService::class.java))
        }
        refresh()
    }

    private fun askOverlay() {
        Toast.makeText(this, "请先授予悬浮窗权限", Toast.LENGTH_SHORT).show()
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun toggle() {
        if (State.running) {
            startService(Intent(this, WeakVpnService::class.java).setAction(WeakVpnService.ACTION_STOP))
            return
        }
        if (Store.overlayOn && !Settings.canDrawOverlays(this)) { askOverlay(); return }
        val i = VpnService.prepare(this)
        if (i != null) startActivityForResult(i, REQ_VPN) else launch()
    }

    private fun launch() {
        startService(Intent(this, WeakVpnService::class.java).setAction(WeakVpnService.ACTION_START))
        if (Store.overlayOn && Settings.canDrawOverlays(this)) startService(Intent(this, OverlayService::class.java))
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VPN && resultCode == RESULT_OK) launch()
    }
}

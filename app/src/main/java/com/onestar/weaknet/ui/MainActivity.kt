package com.onestar.weaknet.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.onestar.weaknet.data.Presets
import com.onestar.weaknet.data.Profile
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.net.State
import com.onestar.weaknet.net.WeakVpnService
import com.onestar.weaknet.update.UpdateChecker
import com.onestar.weaknet.update.UpdateDialog
import com.onestar.weaknet.update.UpdateResult

class MainActivity : Activity() {
    private val REQ_VPN = 1001
    private var builtDark = true
    private var firstStart = true
    private val presetRows = LinkedHashMap<String, RowView>()
    private val customRows = LinkedHashMap<String, RowView>()
    private lateinit var customList: LinearLayout
    private lateinit var emptyHint: TextView
    private lateinit var tileText: TextView
    private lateinit var globalView: ImageView
    private lateinit var iconView: ImageView
    private lateinit var appRow: RowView
    private lateinit var liveRow: LinearLayout
    private lateinit var openBtn: IconLabel
    private lateinit var pauseBtn: IconLabel
    private lateinit var startBtn: IconLabel
    private val listener: () -> Unit = { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        rebuild()
        if (savedInstanceState == null && Store.autoUpdate) checkUpdateOnLaunch()
    }

    private fun checkUpdateOnLaunch() {
        Thread {
            val r = UpdateChecker.check(UpdateChecker.version(this))
            if (r is UpdateResult.Success && r.info.hasUpdate && r.info.latestTag != Store.ignoredVersion) {
                runOnUiThread { if (!isFinishing && !isDestroyed) UpdateDialog.show(this, r.info) }
            }
        }.start()
    }

    private fun rebuild() {
        Ui.applyWindow(this)
        builtDark = Store.dark
        setContentView(build())
        rebuildCustomList()
        refresh()
    }

    override fun onStart() {
        super.onStart()
        if (builtDark != Store.dark) rebuild()
        else if (!firstStart) rebuildCustomList()
        firstStart = false
        State.listeners.add(listener)
        refresh()
    }

    override fun onStop() { super.onStop(); State.listeners.remove(listener) }

    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
    private fun dp(v: Int) = Ui.dp(this, v)

    private fun scrollOf(content: View): ScrollView = ScrollView(this).apply {
        Ui.thin(this)
        addView(content)
    }

    private fun build(): View {
        presetRows.clear()
        val root = Ui.page(this)

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(Icons.view(this, Ic.LOGO, 36, 0))
        head.addView(View(this), lp(0, 1, 1f))
        val gear = Icons.view(this, Ic.GEAR, 24, Pal.text)
        gear.setOnClickListener { Ui.go(this, Intent(this, SettingsActivity::class.java)) }
        head.addView(gear, lp(dp(44), dp(44)))
        root.addView(head)

        val tile = FrameLayout(this).apply { background = Ui.rect(this@MainActivity, Pal.press, Ui.ROW_R) }
        tileText = Ui.text(this, "", Ui.B, Pal.accent, true).apply { gravity = Gravity.CENTER }
        globalView = Icons.view(this, Ic.GLOBAL, 24, Pal.accent)
        iconView = ImageView(this).apply { visibility = View.GONE; setPadding(dp(4), dp(4), dp(4), dp(4)) }
        tile.addView(tileText, FrameLayout.LayoutParams(-1, -1))
        tile.addView(globalView, FrameLayout.LayoutParams(-1, -1))
        tile.addView(iconView, FrameLayout.LayoutParams(-1, -1))
        val appBox = Ui.card(this)
        appRow = RowView(this, "", "应用选择", tile.also { it.minimumWidth = dp(40); it.minimumHeight = dp(40) })
        appRow.setOnClickListener { Ui.go(this, Intent(this, AppPickActivity::class.java)) }
        appBox.addView(appRow)
        root.addView(appBox, lp(-1, -2).apply { topMargin = dp(8) })

        val presetList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (p in Presets.all) {
            val copy = Icons.view(this, Ic.COPY, 20, Pal.sub).apply { setPadding(dp(10), dp(10), dp(10), dp(10)) }
            copy.setOnClickListener { openEdit(null, p.id) }
            val row = RowView(this, p.name, p.summary(), null, copy)
            row.setOnClickListener { selectProfile(p) }
            presetRows[p.id] = row
            presetList.addView(row)
        }
        root.addView(group("预设", null, scrollOf(presetList)), lp(-1, 0, 1.2f).apply { topMargin = dp(16) })

        val add = Ui.action(this, Ui.TEXT, "新增", Ic.PLUS).apply { setPadding(dp(10), dp(4), dp(10), dp(4)) }
        add.setOnClickListener { openEdit(null, null) }
        customList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        emptyHint = Ui.text(this, "暂无自定义配置", Ui.S, Pal.sub).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(16))
        }
        root.addView(group("自定义", add, scrollOf(customList)), lp(-1, 0, 1f).apply { topMargin = dp(12) })

        liveRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; visibility = View.GONE }
        openBtn = Ui.action(this, Ui.SECONDARY, "打开被测应用", Ic.OPEN)
        openBtn.setOnClickListener { openTarget() }
        pauseBtn = Ui.action(this, Ui.SECONDARY, "暂停限制", Ic.PAUSE)
        pauseBtn.setOnClickListener { State.shaper.paused = !State.shaper.paused; State.notifyChanged() }
        liveRow.addView(openBtn, lp(0, -2, 1f))
        liveRow.addView(pauseBtn, lp(0, -2, 1f).apply { leftMargin = dp(8) })
        root.addView(liveRow, lp(-1, -2).apply { topMargin = dp(12) })

        startBtn = Ui.action(this, Ui.PRIMARY, "开始测试", Ic.PLAY)
        startBtn.setOnClickListener { toggle() }
        root.addView(startBtn, lp(-1, dp(52)).apply { topMargin = dp(12) })
        return root
    }

    private fun group(title: String, action: View?, content: View): LinearLayout {
        val g = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val h = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        h.addView(Ui.groupTitle(this, title), lp(0, -2, 1f))
        if (action != null) h.addView(action)
        g.addView(h)
        val card = Ui.card(this)
        card.addView(content, lp(-1, -1))
        g.addView(card, lp(-1, 0, 1f))
        return g
    }

    private fun rebuildCustomList() {
        customList.removeAllViews()
        customRows.clear()
        val list = Store.customs()
        if (list.isEmpty()) customList.addView(emptyHint)
        for (p in list) {
            val edit = Icons.view(this, Ic.EDIT, 20, Pal.sub).apply { setPadding(dp(10), dp(10), dp(10), dp(10)) }
            edit.setOnClickListener { openEdit(p.id, null) }
            val row = RowView(this, p.name, p.summary(), null, edit)
            row.setOnClickListener { selectProfile(p) }
            customRows[p.id] = row
            customList.addView(row)
        }
        refresh()
    }

    private fun openEdit(id: String?, from: String?) {
        val i = Intent(this, ConfigEditActivity::class.java)
        if (id != null) i.putExtra("id", id)
        if (from != null) i.putExtra("from", from)
        Ui.go(this, i)
    }

    private fun selectProfile(p: Profile) {
        Store.selectedId = p.id
        if (State.running) State.shaper.setProfile(p)
        State.notifyChanged()
        refresh()
    }

    private fun labelOf(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    private fun refresh() {
        val sel = Store.selectedId
        for ((id, r) in presetRows) r.mark(id == sel)
        for ((id, r) in customRows) r.mark(id == sel)

        val l = Store.scopedPkgs()
        appRow.titleV.text = if (l.isEmpty()) "全部应用" else l.joinToString("、") { labelOf(it) }
        var showIcon = false
        if (l.size == 1) {
            try {
                iconView.setImageDrawable(packageManager.getApplicationIcon(l[0]))
                showIcon = true
            } catch (_: Exception) {}
        }
        iconView.visibility = if (showIcon) View.VISIBLE else View.GONE
        globalView.visibility = if (l.isEmpty()) View.VISIBLE else View.GONE
        tileText.visibility = if (!showIcon && l.isNotEmpty()) View.VISIBLE else View.GONE
        tileText.text = l.size.toString()

        val run = State.running
        startBtn.text = if (run) "停止测试" else "开始测试"
        startBtn.setIcon(if (run) Ic.STOP else Ic.PLAY, Pal.white, 20)
        val fill = if (run) Pal.danger else Pal.accent
        startBtn.background = Ui.pressable(this, fill, (fill and 0x00FFFFFF) or 0xCC000000.toInt(), Ui.BTN_R)
        liveRow.visibility = if (run) View.VISIBLE else View.GONE
        openBtn.visibility = if (l.isNotEmpty()) View.VISIBLE else View.GONE
        pauseBtn.text = if (State.shaper.paused) "恢复限制" else "暂停限制"
        pauseBtn.setIcon(if (State.shaper.paused) Ic.PLAY else Ic.PAUSE, Pal.text)
    }

    private fun openTarget() {
        val l = Store.scopedPkgs()
        if (l.size == 1) packageManager.getLaunchIntentForPackage(l[0])?.let { startActivity(it) }
        else if (l.size > 1) {
            AlertDialog.Builder(this, Ui.dlg()).setTitle("选择要打开的应用")
                .setItems(l.map { labelOf(it) }.toTypedArray()) { _, w ->
                    packageManager.getLaunchIntentForPackage(l[w])?.let { startActivity(it) }
                }.show()
        }
    }

    private fun toggle() {
        if (State.running) {
            startService(Intent(this, WeakVpnService::class.java).setAction(WeakVpnService.ACTION_STOP))
            return
        }
        if ((Store.overlayOn || Store.infoOn) && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "需要先授予悬浮窗权限", Toast.LENGTH_SHORT).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        val i = VpnService.prepare(this)
        if (i != null) startActivityForResult(i, REQ_VPN) else launch()
    }

    private fun launch() {
        startService(Intent(this, WeakVpnService::class.java).setAction(WeakVpnService.ACTION_START))
        if (Settings.canDrawOverlays(this)) {
            if (Store.overlayOn) startService(Intent(this, OverlayService::class.java))
            if (Store.infoOn) startService(Intent(this, InfoOverlayService::class.java))
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VPN && resultCode == RESULT_OK) launch()
    }
}

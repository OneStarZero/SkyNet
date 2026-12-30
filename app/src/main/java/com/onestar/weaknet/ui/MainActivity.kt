package com.onestar.weaknet.ui

import android.animation.LayoutTransition
import android.animation.ObjectAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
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
    private var lastRunning = false
    private var pulse: ObjectAnimator? = null
    private val presetCards = LinkedHashMap<String, View>()
    private val customRows = ArrayList<Pair<String, View>>()
    private lateinit var customList: LinearLayout
    private lateinit var emptyHint: TextView
    private lateinit var tileText: TextView
    private lateinit var globalView: ImageView
    private lateinit var iconView: ImageView
    private lateinit var appTitle: TextView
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
        pulse?.cancel(); pulse = null; lastRunning = false
        Ui.applyWindow(this)
        builtDark = Store.dark
        val v = build()
        setContentView(v)
        Ui.fadeIn(v)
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

    private fun box(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = Ui.rect(this@MainActivity, Pal.card, 20, Pal.stroke)
        setPadding(dp(12), dp(10), dp(12), dp(10))
    }

    private fun build(): View {
        presetCards.clear()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutTransition = LayoutTransition().apply { enableTransitionType(LayoutTransition.CHANGING) }
            setPadding(dp(14), Ui.statusBarHeight(this@MainActivity) + dp(6), dp(14), dp(12))
        }

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(Ui.text(this, "SkyNet", 24f, Pal.text, true))
        titles.addView(Ui.text(this, "弱网模拟 · 本地 VPN", 12f, Pal.sub))
        head.addView(Icons.view(this, Ic.LOGO, 34, 0).apply { setPadding(0, 0, dp(10), 0) })
        head.addView(titles, lp(0, -2, 1f))
        val gear = Icons.view(this, Ic.GEAR, 22, Pal.text).apply {
            background = Ui.rect(this@MainActivity, Pal.card, 14, Pal.stroke)
        }
        gear.setOnClickListener { Ui.go(this, Intent(this, SettingsActivity::class.java)) }
        Ui.press(gear)
        head.addView(gear, lp(dp(42), dp(42)))
        root.addView(head)

        val appCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = Ui.rect(this@MainActivity, Pal.card, 20, Pal.stroke)
            setPadding(dp(12), dp(10), dp(14), dp(10))
        }
        val tile = FrameLayout(this).apply { background = Ui.rect(this@MainActivity, Pal.accentSoft, 12) }
        tileText = Ui.text(this, "", 20f, Pal.accent, true).apply { gravity = Gravity.CENTER }
        globalView = Icons.view(this, Ic.GLOBAL, 24, Pal.accent)
        iconView = ImageView(this).apply { visibility = View.GONE; setPadding(dp(4), dp(4), dp(4), dp(4)) }
        tile.addView(tileText, FrameLayout.LayoutParams(-1, -1))
        tile.addView(iconView, FrameLayout.LayoutParams(-1, -1))
        tile.addView(globalView, FrameLayout.LayoutParams(-1, -1))
        appCard.addView(tile, lp(dp(44), dp(44)))
        val at = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        appTitle = Ui.text(this, "", 15f, Pal.text, true).apply { maxLines = 1 }
        at.addView(appTitle)
        at.addView(Ui.text(this, "应用选择 · 点击更换被测应用", 11f, Pal.sub))
        appCard.addView(at, lp(0, -2, 1f).apply { leftMargin = dp(12) })
        appCard.addView(Icons.view(this, Ic.CHEVRON, 20, Pal.sub))
        appCard.setOnClickListener { Ui.go(this, Intent(this, AppPickActivity::class.java)) }
        Ui.press(appCard)
        root.addView(appCard, lp(-1, -2).apply { topMargin = dp(10) })

        val presetBox = box()
        val ph = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        ph.addView(Ui.text(this, "预设", 15f, Pal.text, true), lp(0, -2, 1f))
        ph.addView(Ui.text(this, "长按可复制为自定义", 11f, Pal.sub))
        presetBox.addView(ph)
        val psv = ScrollView(this).apply { isVerticalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER }
        psv.addView(buildPresetGrid())
        presetBox.addView(psv, lp(-1, 0, 1f).apply { topMargin = dp(6) })
        root.addView(presetBox, lp(-1, 0, 1.2f).apply { topMargin = dp(10) })

        val customBox = box()
        val ch = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        ch.addView(Ui.text(this, "自定义", 15f, Pal.text, true), lp(0, -2, 1f))
        val add = Ui.iconPill(this, Ic.PLUS, "新增", Pal.info)
        add.setOnClickListener { openEdit(null, null) }
        Ui.press(add)
        ch.addView(add)
        customBox.addView(ch)
        customList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        emptyHint = Ui.text(this, "还没有自定义配置,点击右上角新增", 12f, Pal.sub).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(14), 0, dp(14))
        }
        customList.addView(emptyHint)
        val csv = ScrollView(this).apply { isVerticalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER }
        csv.addView(customList)
        customBox.addView(csv, lp(-1, 0, 1f).apply { topMargin = dp(6) })
        root.addView(customBox, lp(-1, 0, 1f).apply { topMargin = dp(10) })

        liveRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; visibility = View.GONE }
        openBtn = Ui.iconButton(this, Ic.OPEN, "打开应用")
        openBtn.setOnClickListener { openTarget() }
        Ui.press(openBtn)
        pauseBtn = Ui.iconButton(this, Ic.PAUSE, "暂停")
        pauseBtn.setOnClickListener { State.shaper.paused = !State.shaper.paused; State.notifyChanged() }
        Ui.press(pauseBtn)
        liveRow.addView(openBtn, lp(0, -2, 1f))
        liveRow.addView(pauseBtn, lp(0, -2, 1f).apply { leftMargin = dp(8) })
        root.addView(liveRow, lp(-1, -2).apply { topMargin = dp(10) })

        startBtn = IconLabel(this, 17f).apply { setTextColor(0xFFFFFFFF.toInt()) }
        startBtn.setOnClickListener { toggle() }
        Ui.press(startBtn)
        root.addView(startBtn, lp(-1, dp(54)).apply { topMargin = dp(10) })
        return root
    }

    private fun buildPresetGrid(): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val list = Presets.all
        var i = 0
        var idx = 0
        while (i < list.size) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (k in 0..1) {
                if (i + k < list.size) {
                    val p = list[i + k]
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), dp(9), dp(12), dp(9))
                    }
                    card.addView(Ui.text(this, p.name, 14f, Pal.text, true).apply { maxLines = 1 })
                    card.addView(Ui.text(this, p.summary(), 11f, Pal.sub).apply { maxLines = 1 })
                    card.setOnClickListener { selectProfile(p, card) }
                    card.setOnLongClickListener { openEdit(null, p.id); true }
                    Ui.press(card)
                    presetCards[p.id] = card
                    row.addView(card, lp(0, -2, 1f).apply {
                        topMargin = dp(3); bottomMargin = dp(3)
                        leftMargin = if (k == 1) dp(6) else 0
                    })
                    Ui.enter(card, idx++)
                } else {
                    row.addView(View(this), lp(0, 1, 1f).apply { leftMargin = dp(6) })
                }
            }
            col.addView(row)
            i += 2
        }
        return col
    }

    private fun rebuildCustomList() {
        customList.removeAllViews()
        customRows.clear()
        val list = Store.customs()
        customList.addView(emptyHint)
        emptyHint.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        for ((i, p) in list.withIndex()) {
            val row = customRow(p)
            customRows.add(p.id to row)
            customList.addView(row, lp(-1, -2).apply { topMargin = dp(3); bottomMargin = dp(3) })
            Ui.enter(row, i)
        }
        refresh()
    }

    private fun customRow(p: Profile): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(6), dp(2), dp(6))
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(Ui.text(this, p.name, 15f, Pal.text, true).apply { maxLines = 1 })
        texts.addView(Ui.text(this, p.summary(), 11f, Pal.sub).apply { maxLines = 1 })
        row.addView(texts, lp(0, -2, 1f))
        val edit = Icons.view(this, Ic.EDIT, 20, Pal.accent).apply { setPadding(dp(12), dp(8), dp(12), dp(8)) }
        edit.setOnClickListener { openEdit(p.id, null) }
        row.addView(edit)
        row.setOnClickListener { selectProfile(p, row) }
        row.setOnLongClickListener { confirmDelete(p); true }
        Ui.press(row)
        return row
    }

    private fun openEdit(id: String?, from: String?) {
        val i = Intent(this, ConfigEditActivity::class.java)
        if (id != null) i.putExtra("id", id)
        if (from != null) i.putExtra("from", from)
        Ui.go(this, i)
    }

    private fun confirmDelete(p: Profile) {
        AlertDialog.Builder(this, Ui.dlg()).setTitle("删除「${p.name}」?")
            .setPositiveButton("删除") { _, _ ->
                Store.saveCustoms(Store.customs().filter { it.id != p.id })
                if (Store.selectedId == p.id) {
                    Store.selectedId = "loss100"
                    if (State.running) State.shaper.setProfile(Presets.all[0])
                }
                rebuildCustomList()
            }.setNegativeButton("取消", null).show()
    }

    private fun selectProfile(p: Profile, v: View) {
        Store.selectedId = p.id
        if (State.running) State.shaper.setProfile(p)
        Ui.pop(v)
        State.notifyChanged()
        refresh()
    }

    private fun labelOf(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    private fun refresh() {
        val sel = Store.selectedId
        for ((id, v) in presetCards) {
            v.background = Ui.rect(this, if (id == sel) Pal.accentSoft else Pal.card2, 14, if (id == sel) Pal.accent else Pal.stroke, 1)
        }
        for ((id, v) in customRows) {
            v.background = Ui.rect(this, if (id == sel) Pal.accentSoft else Pal.card2, 14, if (id == sel) Pal.accent else Pal.stroke, 1)
        }

        val l = Store.scopedPkgs()
        appTitle.text = if (l.isEmpty()) "全局(所有应用)" else l.joinToString("、") { labelOf(it) }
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
        startBtn.setIcon(if (run) Ic.STOP else Ic.PLAY, 0xFFFFFFFF.toInt(), 20)
        startBtn.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(if (run) Pal.stopA else Pal.startA, if (run) Pal.stopB else Pal.startB)
        ).apply { cornerRadius = dp(16).toFloat() }
        if (run != lastRunning) {
            lastRunning = run
            if (run) {
                pulse = ObjectAnimator.ofFloat(startBtn, "alpha", 1f, 0.8f).apply {
                    duration = 900; repeatCount = ObjectAnimator.INFINITE; repeatMode = ObjectAnimator.REVERSE; start()
                }
            } else {
                pulse?.cancel(); pulse = null; startBtn.alpha = 1f
            }
            Ui.pop(startBtn)
        }
        liveRow.visibility = if (run) View.VISIBLE else View.GONE
        openBtn.visibility = if (l.isNotEmpty()) View.VISIBLE else View.GONE
        pauseBtn.text = if (State.shaper.paused) "继续" else "暂停"
        pauseBtn.setIcon(if (State.shaper.paused) Ic.PLAY else Ic.PAUSE, Pal.text)
    }

    private fun openTarget() {
        val l = Store.scopedPkgs()
        if (l.size == 1) packageManager.getLaunchIntentForPackage(l[0])?.let { startActivity(it) }
        else if (l.size > 1) {
            AlertDialog.Builder(this, Ui.dlg()).setTitle("打开应用")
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
            Toast.makeText(this, "请先授予悬浮窗权限", Toast.LENGTH_SHORT).show()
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

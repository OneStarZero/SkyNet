package com.onestar.weaknet.ui

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.onestar.weaknet.R
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.net.State
import com.onestar.weaknet.net.WeakVpnService

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var lp: WindowManager.LayoutParams
    private var root: LinearLayout? = null
    private lateinit var ball: TextView
    private lateinit var panel: LinearLayout
    private lateinit var title: TextView
    private lateinit var pauseBtn: TextView
    private lateinit var listBox: LinearLayout
    private val listener: () -> Unit = { refresh() }

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = Ui.dp(this@OverlayService, 12); y = Ui.dp(this@OverlayService, 160) }
        build()
        State.listeners.add(listener)
        refresh()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_NOT_STICKY

    override fun onDestroy() {
        State.listeners.remove(listener)
        root?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        super.onDestroy()
    }

    private fun build() {
        val c = this
        val r = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        ball = Ui.text(c, "SN", 14f, Ui.col(c, R.color.bg_top), true).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(Ui.dp(c, 48), Ui.dp(c, 48))
        }
        panel = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rect(c, Ui.col(c, R.color.card), 22, Ui.col(c, R.color.card_stroke))
            setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(Ui.dp(c, 240), -2).apply { topMargin = Ui.dp(c, 8) }
        }
        title = Ui.text(c, "", 14f, Ui.col(c, R.color.text_primary), true)
        panel.addView(title)
        pauseBtn = Ui.button(c, "暂停", false).apply { textSize = 14f }
        pauseBtn.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(c, 8) }
        pauseBtn.setOnClickListener { State.shaper.paused = !State.shaper.paused; State.notifyChanged() }
        panel.addView(pauseBtn)
        panel.addView(Ui.text(c, "切换模板", 12f, Ui.col(c, R.color.text_secondary)).apply { setPadding(0, Ui.dp(c, 8), 0, Ui.dp(c, 4)) })
        listBox = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        panel.addView(ScrollView(c).apply {
            addView(listBox)
            layoutParams = LinearLayout.LayoutParams(-1, Ui.dp(c, 200))
        })
        val stop = Ui.button(c, "停止测试", false).apply { textSize = 14f; setTextColor(Ui.col(c, R.color.danger)) }
        stop.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(c, 8) }
        stop.setOnClickListener {
            startService(Intent(c, WeakVpnService::class.java).setAction(WeakVpnService.ACTION_STOP))
        }
        panel.addView(stop)
        r.addView(ball); r.addView(panel)

        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f; var moved = false
        ball.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = lp.x; sy = lp.y; tx = e.rawX; ty = e.rawY; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt(); val dy = (e.rawY - ty).toInt()
                    if (Math.abs(dx) > 8 || Math.abs(dy) > 8) moved = true
                    if (moved) { lp.x = sx + dx; lp.y = sy + dy; wm.updateViewLayout(r, lp) }
                }
                MotionEvent.ACTION_UP -> if (!moved) {
                    panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                    wm.updateViewLayout(r, lp)
                }
            }
            true
        }
        root = r
        wm.addView(r, lp)
    }

    private fun refresh() {
        val c = this
        val paused = State.shaper.paused
        ball.background = Ui.rect(c, Ui.col(c, if (paused) R.color.warn else R.color.ok), 24)
        title.text = (if (paused) "已暂停 · " else "") + Store.current().name
        pauseBtn.text = if (paused) "继续整形" else "暂停(直通)"
        listBox.removeAllViews()
        for (p in Store.profiles()) {
            val sel = p.id == Store.selectedId
            val t = Ui.text(c, (if (sel) "● " else "○ ") + p.name, 14f,
                Ui.col(c, if (sel) R.color.accent else R.color.text_primary), sel).apply {
                setPadding(0, Ui.dp(c, 8), 0, Ui.dp(c, 8))
                setOnClickListener {
                    Store.selectedId = p.id
                    State.shaper.setProfile(p)
                    State.notifyChanged()
                }
            }
            listBox.addView(t)
        }
    }
}

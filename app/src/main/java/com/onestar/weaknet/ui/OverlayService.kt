package com.onestar.weaknet.ui

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.net.State
import com.onestar.weaknet.net.WeakVpnService

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var lp: WindowManager.LayoutParams
    private var root: LinearLayout? = null
    private lateinit var ball: ImageView
    private lateinit var panel: LinearLayout
    private lateinit var title: TextView
    private lateinit var pauseBtn: IconLabel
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
        ball = Icons.view(c, Ic.SIGNAL, 26, 0xFFFFFFFF.toInt()).apply {
            layoutParams = LinearLayout.LayoutParams(Ui.dp(c, 48), Ui.dp(c, 48))
        }
        panel = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rect(c, Pal.card, 22, Pal.stroke)
            setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(Ui.dp(c, 240), -2).apply { topMargin = Ui.dp(c, 8) }
        }
        title = Ui.text(c, "", 14f, Pal.text, true)
        panel.addView(title)
        pauseBtn = Ui.iconButton(c, Ic.PAUSE, "暂停")
        pauseBtn.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(c, 8) }
        pauseBtn.setOnClickListener { State.shaper.paused = !State.shaper.paused; State.notifyChanged() }
        panel.addView(pauseBtn)
        panel.addView(Ui.text(c, "切换模板", 12f, Pal.sub).apply { setPadding(0, Ui.dp(c, 8), 0, Ui.dp(c, 4)) })
        listBox = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        panel.addView(ScrollView(c).apply {
            addView(listBox)
            layoutParams = LinearLayout.LayoutParams(-1, Ui.dp(c, 200))
        })
        val stop = Ui.iconButton(c, Ic.STOP, "停止测试", false, Pal.danger)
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
        ball.background = Ui.rect(c, if (paused) Pal.warn else Pal.ok, 24)
        title.text = (if (paused) "已暂停 · " else "") + Store.current().name
        pauseBtn.text = if (paused) "继续整形" else "暂停(直通)"
        pauseBtn.setIcon(if (paused) Ic.PLAY else Ic.PAUSE, Pal.text)
        listBox.removeAllViews()
        for (p in Store.profiles()) {
            val sel = p.id == Store.selectedId
            val t = Ui.text(c, p.name, 14f,
                if (sel) Pal.accent else Pal.text, sel).apply {
                Ui.withIcon(this, if (sel) Ic.RADIO_ON else Ic.RADIO_OFF, if (sel) Pal.accent else Pal.sub, 16)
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

package com.onestar.weaknet.ui

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.net.State

class InfoOverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var lp: WindowManager.LayoutParams
    private var root: LinearLayout? = null
    private lateinit var title: TextView
    private lateinit var rateUp: IconLabel
    private lateinit var rateDown: IconLabel
    private lateinit var drop: TextView
    private val h = Handler(Looper.getMainLooper())
    private var lastUp = 0L
    private var lastDown = 0L
    private var lastT = 0L
    private var running = true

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
        ).apply { gravity = Gravity.TOP or Gravity.END; x = Ui.dp(this@InfoOverlayService, 12); y = Ui.dp(this@InfoOverlayService, 90) }
        build()
        lastT = System.currentTimeMillis()
        lastUp = State.upBytes.get(); lastDown = State.downBytes.get()
        h.postDelayed(tick, 1000)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_NOT_STICKY

    override fun onDestroy() {
        running = false
        h.removeCallbacksAndMessages(null)
        root?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        super.onDestroy()
    }

    private fun fmt(bps: Double): String = when {
        bps >= 1024 * 1024 -> String.format("%.1f MB/s", bps / 1024 / 1024)
        bps >= 1024 -> String.format("%.1f KB/s", bps / 1024)
        else -> String.format("%.0f B/s", bps)
    }

    private val tick: Runnable = object : Runnable {
        override fun run() {
            if (!running) return
            val now = System.currentTimeMillis()
            val dt = maxOf(1L, now - lastT) / 1000.0
            val u = State.upBytes.get(); val d = State.downBytes.get()
            rateUp.text = fmt((u - lastUp) / dt)
            rateDown.text = fmt((d - lastDown) / dt)
            lastUp = u; lastDown = d; lastT = now
            val paused = State.shaper.paused
            title.text = (if (paused) "已暂停 · " else "") + Store.current().name
            drop.text = "已丢弃 ${State.dropped.get()} 包"
            h.postDelayed(this, 1000)
        }
    }

    private fun build() {
        val c = this
        val r = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rect(c, Pal.card, 16, Pal.stroke)
            setPadding(Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 12), Ui.dp(c, 8))
            alpha = 0.92f
        }
        title = Ui.text(c, "", 12f, Pal.accent, true)
        rateUp = IconLabel(c, 12f, false).apply { text = "0 B/s"; setTextColor(Pal.text); setIcon(Ic.UP, Pal.info, 14) }
        rateDown = IconLabel(c, 12f, false).apply { text = "0 B/s"; setTextColor(Pal.text); setIcon(Ic.DOWN, Pal.accent, 14) }
        val rr = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(rateUp)
            addView(rateDown, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = Ui.dp(c, 12) })
        }
        drop = Ui.text(c, "已丢弃 0 包", 11f, Pal.sub)
        r.addView(title); r.addView(rr); r.addView(drop)

        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f
        r.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = lp.x; sy = lp.y; tx = e.rawX; ty = e.rawY }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = sx - (e.rawX - tx).toInt(); lp.y = sy + (e.rawY - ty).toInt()
                    wm.updateViewLayout(r, lp)
                }
            }
            true
        }
        root = r
        wm.addView(r, lp)
        Ui.fadeIn(r)
    }
}

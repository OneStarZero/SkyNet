package com.onestar.weaknet.ui

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.onestar.weaknet.data.Profile
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.net.State

class InfoOverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var lp: WindowManager.LayoutParams
    private var root: LinearLayout? = null
    private lateinit var nameT: TextView
    private lateinit var statusT: TextView
    private lateinit var upV: TextView
    private lateinit var downV: TextView
    private lateinit var dropV: TextView
    private lateinit var rows: LinearLayout
    private val h = Handler(Looper.getMainLooper())
    private var lastUp = 0L
    private var lastDown = 0L
    private var lastT = 0L
    private var shownId: Profile? = null
    private var running = true
    private val listener: () -> Unit = { update(true) }

    private val fg = 0xFFEAF1FF.toInt()
    private val dim = 0xFF9FB2D0.toInt()

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        lp = WindowManager.LayoutParams(
            Ui.dp(this, 232), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = Ui.dp(this@InfoOverlayService, 8); y = Ui.dp(this@InfoOverlayService, 90) }
        build()
        lastT = System.currentTimeMillis()
        lastUp = State.upBytes.get(); lastDown = State.downBytes.get()
        State.listeners.add(listener)
        update(true)
        h.postDelayed(tick, 500)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_NOT_STICKY

    override fun onDestroy() {
        running = false
        State.listeners.remove(listener)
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
            update(false)
            h.postDelayed(this, 500)
        }
    }

    private fun mono(c: android.content.Context, s: String, color: Int, bold: Boolean = false) = TextView(c).apply {
        text = s; textSize = 11f; setTextColor(color)
        typeface = if (bold) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
        maxLines = 1
    }

    private fun line(label: TextView, value: TextView): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(label, LinearLayout.LayoutParams(0, -2, 1f))
        value.gravity = Gravity.END
        addView(value, LinearLayout.LayoutParams(-2, -2))
    }

    private fun update(force: Boolean) {
        val now = System.currentTimeMillis()
        val dt = maxOf(1L, now - lastT) / 1000.0
        val u = State.upBytes.get(); val d = State.downBytes.get()
        if (!force) {
            upV.text = fmt((u - lastUp) / dt)
            downV.text = fmt((d - lastDown) / dt)
            lastUp = u; lastDown = d; lastT = now
        }
        dropV.text = "${State.dropped.get()} 包"
        val paused = State.shaper.paused
        statusT.text = if (paused) "已暂停" else "生效中"
        statusT.setTextColor(if (paused) 0xFFF5B642.toInt() else 0xFF43D98C.toInt())
        val p = State.shaper.profile
        if (force || p !== shownId) {
            shownId = p
            nameT.text = p.name
            rebuildRows(p)
        }
    }

    private fun addRow(label: String, a: Int, b: Int, unit: String) {
        if (a == 0 && b == 0) return
        rows.addView(line(mono(this, label, dim), mono(this, "$a / $b $unit", fg)))
    }

    private fun rebuildRows(p: Profile) {
        rows.removeAllViews()
        addRow("延迟", p.delayUp, p.delayDown, "ms")
        addRow("延迟抖动", p.jitterUp, p.jitterDown, "ms")
        addRow("随机丢包", p.lossUp, p.lossDown, "%")
        addRow("带宽", p.bwUp, p.bwDown, "kbps")
        if (p.passUp > 0 || p.lossMsUp > 0) rows.addView(line(mono(this, "上行连续丢包", dim), mono(this, "${p.passUp} / ${p.lossMsUp} ms", fg)))
        if (p.passDown > 0 || p.lossMsDown > 0) rows.addView(line(mono(this, "下行连续丢包", dim), mono(this, "${p.passDown} / ${p.lossMsDown} ms", fg)))
        addRow("突发发送", p.burstUp, p.burstDown, "ms")
        if (p.protocol != 15) {
            val names = listOf("TCP", "UDP", "DNS").filterIndexed { i, _ -> (p.protocol and (1 shl i)) != 0 }
            rows.addView(line(mono(this, "协议", dim), mono(this, names.joinToString(" "), fg)))
        }
        rows.visibility = if (rows.childCount == 0) android.view.View.GONE else android.view.View.VISIBLE
    }

    private fun build() {
        val c = this
        val r = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rect(c, 0xCC0C1426.toInt(), 10, 0x55FFFFFF)
            setPadding(Ui.dp(c, 8), Ui.dp(c, 6), Ui.dp(c, 8), Ui.dp(c, 6))
        }
        nameT = mono(c, "", fg, true)
        statusT = mono(c, "", fg, true)
        r.addView(line(nameT, statusT))

        val upL = mono(c, "上行", dim).apply { Ui.withIcon(this, Ic.UP, 0xFF35D0C0.toInt(), 11) }
        val downL = mono(c, "下行", dim).apply { Ui.withIcon(this, Ic.DOWN, 0xFF4DA3FF.toInt(), 11) }
        upV = mono(c, "0 B/s", fg)
        downV = mono(c, "0 B/s", fg)
        dropV = mono(c, "0 包", fg)
        r.addView(line(upL, upV))
        r.addView(line(downL, downV))
        r.addView(line(mono(c, "已丢弃", dim), dropV))

        r.addView(android.view.View(c).apply { setBackgroundColor(0x33FFFFFF) },
            LinearLayout.LayoutParams(-1, 1).apply { topMargin = Ui.dp(c, 4); bottomMargin = Ui.dp(c, 4) })
        rows = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        r.addView(rows)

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

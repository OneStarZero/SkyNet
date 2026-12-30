package com.onestar.weaknet.ui

import android.app.Service
import android.content.Intent
import android.graphics.Outline
import android.graphics.PixelFormat
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.ImageView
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
    private lateinit var pauseIv: ImageView
    private lateinit var chevIv: ImageView
    private lateinit var nameBar: TextView
    private lateinit var panel: LinearLayout
    private lateinit var listBox: LinearLayout
    private val listener: () -> Unit = { refresh() }
    private val accent = 0xFF3D7BFF.toInt()
    private val barBg = 0xE61A2742.toInt()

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
        ).apply { gravity = Gravity.TOP or Gravity.START; x = Ui.dp(this@OverlayService, 6); y = Ui.dp(this@OverlayService, 160) }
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
        val w = Ui.dp(c, 112)
        val r = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

        val top = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = Ui.rect(c, barBg, 8, 0x33FFFFFF)
            setPadding(Ui.dp(c, 3), Ui.dp(c, 3), Ui.dp(c, 3), Ui.dp(c, 3))
        }
        val icon = ImageView(c).apply {
            setImageResource(R.drawable.avatar)
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) { o.setOval(0, 0, v.width, v.height) }
            }
        }
        top.addView(icon, LinearLayout.LayoutParams(Ui.dp(c, 24), Ui.dp(c, 24)))
        pauseIv = Icons.view(c, Ic.PAUSE, 14, accent).apply { setPadding(Ui.dp(c, 8), Ui.dp(c, 5), Ui.dp(c, 8), Ui.dp(c, 5)) }
        pauseIv.setOnClickListener { State.shaper.paused = !State.shaper.paused; State.notifyChanged() }
        Ui.press(pauseIv)
        top.addView(pauseIv, LinearLayout.LayoutParams(0, -2, 1f))
        chevIv = Icons.view(c, Ic.CHEV_DOWN, 14, accent).apply { setPadding(Ui.dp(c, 6), Ui.dp(c, 5), Ui.dp(c, 6), Ui.dp(c, 5)) }
        chevIv.setOnClickListener {
            val open = panel.visibility != View.VISIBLE
            panel.visibility = if (open) View.VISIBLE else View.GONE
            chevIv.setImageDrawable(Icons.drawable(c, if (open) Ic.CHEV_UP else Ic.CHEV_DOWN, 14, accent))
            wm.updateViewLayout(r, lp)
        }
        Ui.press(chevIv)
        top.addView(chevIv)
        r.addView(top, LinearLayout.LayoutParams(w, -2))

        nameBar = TextView(c).apply {
            textSize = 10f; setTextColor(0xFFFFFFFF.toInt()); maxLines = 1
            includeFontPadding = false
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            ellipsize = TextUtils.TruncateAt.END
            setPadding(Ui.dp(c, 5), Ui.dp(c, 3), Ui.dp(c, 5), Ui.dp(c, 3))
        }
        r.addView(nameBar, LinearLayout.LayoutParams(w, -2).apply { topMargin = Ui.dp(c, 2) })

        panel = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rect(c, barBg, 8, 0x33FFFFFF)
            setPadding(Ui.dp(c, 6), Ui.dp(c, 3), Ui.dp(c, 6), Ui.dp(c, 3))
            visibility = View.GONE
        }
        listBox = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        panel.addView(ScrollView(c).apply {
            addView(listBox)
            isVerticalScrollBarEnabled = false
        }, LinearLayout.LayoutParams(-1, Ui.dp(c, 110)))
        val stop = IconLabel(c, 10f).apply {
            text = "停止"; setTextColor(0xFFFF6B6B.toInt()); setIcon(Ic.STOP, 0xFFFF6B6B.toInt(), 11)
            background = Ui.rect(c, 0x22FFFFFF, 6)
            setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 4))
        }
        stop.setOnClickListener {
            startService(Intent(c, WeakVpnService::class.java).setAction(WeakVpnService.ACTION_STOP))
        }
        panel.addView(stop, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(c, 3) })
        r.addView(panel, LinearLayout.LayoutParams(w, -2).apply { topMargin = Ui.dp(c, 2) })

        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f; var moved = false
        val drag = View.OnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = lp.x; sy = lp.y; tx = e.rawX; ty = e.rawY; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt(); val dy = (e.rawY - ty).toInt()
                    if (Math.abs(dx) > 8 || Math.abs(dy) > 8) moved = true
                    if (moved) {
                        val m = resources.displayMetrics
                        lp.x = (sx + dx).coerceIn(0, maxOf(0, m.widthPixels - r.width))
                        lp.y = (sy + dy).coerceIn(0, maxOf(0, m.heightPixels - r.height))
                        wm.updateViewLayout(r, lp)
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) {
                    packageManager.getLaunchIntentForPackage(packageName)?.let {
                        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(it)
                    }
                }
            }
            true
        }
        icon.setOnTouchListener(drag)
        nameBar.setOnTouchListener(drag)
        root = r
        wm.addView(r, lp)
        Ui.fadeIn(r)
    }

    private fun refresh() {
        val c = this
        val paused = State.shaper.paused
        pauseIv.setImageDrawable(Icons.drawable(c, if (paused) Ic.PLAY else Ic.PAUSE, 14, accent))
        nameBar.text = Store.current().name
        nameBar.background = Ui.rect(c, if (paused) 0xFFC98100.toInt() else accent, 5)
        listBox.removeAllViews()
        for (p in Store.profiles()) {
            val sel = p.id == Store.selectedId
            val col = if (sel) 0xFF7DB4FF.toInt() else 0xFFEAF1FF.toInt()
            val t = Ui.text(c, p.name, 10f, col, sel).apply {
                Ui.withIcon(this, if (sel) Ic.RADIO_ON else Ic.RADIO_OFF, if (sel) 0xFF7DB4FF.toInt() else 0xFF8CA0BF.toInt(), 11)
                compoundDrawablePadding = Ui.dp(c, 4)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 4))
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

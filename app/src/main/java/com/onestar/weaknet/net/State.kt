package com.onestar.weaknet.net

import android.os.Handler
import android.os.Looper
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

object State {
    @Volatile var running = false
    @Volatile var pcap: PcapWriter? = null
    val shaper = Shaper()
    val listeners = CopyOnWriteArrayList<() -> Unit>()
    val upBytes = AtomicLong()
    val downBytes = AtomicLong()
    val dropped = AtomicLong()
    private val main = Handler(Looper.getMainLooper())

    fun resetStats() { upBytes.set(0); downBytes.set(0); dropped.set(0) }

    @Synchronized
    fun setPcap(on: Boolean, dir: File?) {
        if (on) {
            if (pcap == null && dir != null) pcap = try { PcapWriter(dir) } catch (_: Exception) { null }
        } else {
            pcap?.close()
            pcap = null
        }
    }

    fun notifyChanged() {
        main.post { for (l in listeners) l() }
    }
}

package com.onestar.weaknet.net

import android.os.Handler
import android.os.Looper
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

object State {
    @Volatile var running = false
    val shaper = Shaper()
    val listeners = CopyOnWriteArrayList<() -> Unit>()
    val upBytes = AtomicLong()
    val downBytes = AtomicLong()
    val dropped = AtomicLong()
    private val main = Handler(Looper.getMainLooper())

    fun resetStats() { upBytes.set(0); downBytes.set(0); dropped.set(0) }

    fun notifyChanged() {
        main.post { for (l in listeners) l() }
    }
}

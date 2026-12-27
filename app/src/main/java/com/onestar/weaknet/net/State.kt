package com.onestar.weaknet.net

import android.os.Handler
import android.os.Looper
import java.util.concurrent.CopyOnWriteArrayList

object State {
    @Volatile var running = false
    val shaper = Shaper()
    val listeners = CopyOnWriteArrayList<() -> Unit>()
    private val main = Handler(Looper.getMainLooper())

    fun notifyChanged() {
        main.post { for (l in listeners) l() }
    }
}

package com.onestar.weaknet.net

import com.onestar.weaknet.data.Presets
import com.onestar.weaknet.data.Profile
import java.util.Random

class Shaper {
     @Volatile var profile: Profile = Presets.all[0]
        private set
    @Volatile var paused = false
    @Volatile private var epoch = System.currentTimeMillis()
    private val rnd = Random()

    fun setProfile(p: Profile) { profile = p; epoch = System.currentTimeMillis() }

    fun blocked(): Boolean {
        if (paused) return false
        val p = profile
        if (p.blackhole) return true
        if (p.cutOn > 0 && p.cutOff > 0) {
            val t = (System.currentTimeMillis() - epoch) % (p.cutOn + p.cutOff)
            return t >= p.cutOn
        }
        return false
    }

    fun delay(up: Boolean): Long {
        if (paused) return 0
        val p = profile
        val base = if (up) p.delayUp else p.delayDown
        val j = if (p.jitter > 0) rnd.nextInt(2 * p.jitter + 1) - p.jitter else 0
        return maxOf(0, base + j).toLong()
    }

    fun lost(up: Boolean): Boolean {
        if (paused) return false
        val pc = if (up) profile.lossUp else profile.lossDown
        return pc > 0 && rnd.nextInt(100) < pc
    }

    fun serialMs(up: Boolean, bytes: Int): Long {
        if (paused) return 0
        val kbps = if (up) profile.bwUp else profile.bwDown
        return if (kbps <= 0) 0 else bytes * 8L / kbps
    }

    fun rtoPenalty(): Long = 200L + rnd.nextInt(400)
}

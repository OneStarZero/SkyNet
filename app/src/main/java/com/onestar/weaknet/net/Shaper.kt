package com.onestar.weaknet.net

import com.onestar.weaknet.data.Presets
import com.onestar.weaknet.data.Profile
import java.util.Random

class Shaper {
    @Volatile var profile: Profile = Presets.all[0]
        private set
    @Volatile var paused = false
    @Volatile private var epoch = System.currentTimeMillis()
    @Volatile private var ipRules: List<IntArray> = emptyList()
    private val rnd = Random()

    fun setProfile(p: Profile) { profile = p; epoch = System.currentTimeMillis() }

    fun setIps(s: String) {
        val l = ArrayList<IntArray>()
        for (e in s.split("|", ",", " ", "\n")) {
            val t = e.trim()
            if (t.isEmpty()) continue
            val parts = t.split("/")
            val o = parts[0].split(".")
            if (o.size != 4) continue
            val a = o.map { it.toIntOrNull() ?: -1 }
            if (a.any { it < 0 || it > 255 }) continue
            val addr = (a[0] shl 24) or (a[1] shl 16) or (a[2] shl 8) or a[3]
            val bits = (parts.getOrNull(1)?.toIntOrNull() ?: 32).coerceIn(0, 32)
            val mask = if (bits == 0) 0 else (-1 shl (32 - bits))
            l.add(intArrayOf(addr and mask, mask))
        }
        ipRules = l
    }

    fun matches(bit: Int, ip: ByteArray): Boolean {
        if (paused) return false
        if ((profile.protocol and bit) == 0) return false
        val r = ipRules
        if (r.isEmpty()) return true
        val v = Pkt.u32(ip, 0)
        return r.any { (v and it[1]) == it[0] }
    }

    private fun rate(up: Boolean) = if (up) profile.lossUp else profile.lossDown

    fun inLossWindow(up: Boolean): Boolean {
        val p = profile
        val pass = if (up) p.passUp else p.passDown
        val loss = if (up) p.lossMsUp else p.lossMsDown
        if (pass <= 0 || loss <= 0) return false
        val t = (System.currentTimeMillis() - epoch) % (pass + loss)
        return t >= pass
    }

    private fun windowRemaining(up: Boolean): Long {
        val p = profile
        val pass = if (up) p.passUp else p.passDown
        val loss = if (up) p.lossMsUp else p.lossMsDown
        val t = (System.currentTimeMillis() - epoch) % (pass + loss)
        return (pass + loss) - t
    }

    fun blockedDir(up: Boolean): Boolean {
        if (paused) return false
        if (rate(up) >= 100) return true
        return inLossWindow(up)
    }

    fun udpHold(up: Boolean): Long {
        if (!blockedDir(up)) return 0
        if (rate(up) >= 100) return -1
        val burst = if (up) profile.burstUp else profile.burstDown
        return if (burst > 0) windowRemaining(up) else -1
    }

    fun delay(up: Boolean): Long {
        if (paused) return 0
        val p = profile
        val base = if (up) p.delayUp else p.delayDown
        val jit = if (up) p.jitterUp else p.jitterDown
        val j = if (jit > 0) rnd.nextInt(2 * jit + 1) - jit else 0
        return maxOf(0, base + j).toLong()
    }

    fun lost(up: Boolean): Boolean {
        if (paused) return false
        val pc = rate(up)
        return pc in 1..99 && rnd.nextInt(100) < pc
    }

    fun serialMs(up: Boolean, bytes: Int): Long {
        if (paused) return 0
        val kbps = if (up) profile.bwUp else profile.bwDown
        return if (kbps <= 0) 0 else bytes * 8L / kbps
    }

    fun rtoPenalty(): Long = 200L + rnd.nextInt(400)
}

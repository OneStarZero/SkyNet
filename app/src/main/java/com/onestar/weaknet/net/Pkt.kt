package com.onestar.weaknet.net

object Pkt {
    fun u16(b: ByteArray, o: Int) = ((b[o].toInt() and 0xFF) shl 8) or (b[o + 1].toInt() and 0xFF)
    fun u32(b: ByteArray, o: Int) = ((b[o].toInt() and 0xFF) shl 24) or ((b[o + 1].toInt() and 0xFF) shl 16) or
            ((b[o + 2].toInt() and 0xFF) shl 8) or (b[o + 3].toInt() and 0xFF)

    fun p16(b: ByteArray, o: Int, v: Int) { b[o] = (v ushr 8).toByte(); b[o + 1] = v.toByte() }
    fun p32(b: ByteArray, o: Int, v: Int) {
        b[o] = (v ushr 24).toByte(); b[o + 1] = (v ushr 16).toByte(); b[o + 2] = (v ushr 8).toByte(); b[o + 3] = v.toByte()
    }

    fun sum(b: ByteArray, off: Int, len: Int, init: Long): Long {
        var s = init
        var i = off
        val end = off + len
        while (i + 1 < end) { s += ((b[i].toInt() and 0xFF) shl 8) or (b[i + 1].toInt() and 0xFF); i += 2 }
        if (i < end) s += (b[i].toInt() and 0xFF) shl 8
        return s
    }

    fun fold(s0: Long): Int {
        var s = s0
        while ((s ushr 16) != 0L) s = (s and 0xFFFF) + (s ushr 16)
        return (s.inv() and 0xFFFF).toInt()
    }

    private fun ipHeader(total: Int, proto: Int, src: ByteArray, dst: ByteArray): ByteArray {
        val p = ByteArray(total)
        p[0] = 0x45.toByte()
        p16(p, 2, total)
        p[6] = 0x40.toByte()
        p[8] = 64
        p[9] = proto.toByte()
        System.arraycopy(src, 0, p, 12, 4)
        System.arraycopy(dst, 0, p, 16, 4)
        p16(p, 10, fold(sum(p, 0, 20, 0)))
        return p
    }

    fun tcp(src: ByteArray, dst: ByteArray, sp: Int, dp: Int, seq: Int, ack: Int, flags: Int, win: Int,
            pl: ByteArray?, off: Int, len: Int): ByteArray {
        val l = 20 + len
        val p = ipHeader(20 + l, 6, src, dst)
        val t = 20
        p16(p, t, sp); p16(p, t + 2, dp); p32(p, t + 4, seq); p32(p, t + 8, ack)
        p[t + 12] = 0x50.toByte(); p[t + 13] = flags.toByte(); p16(p, t + 14, win)
        if (len > 0 && pl != null) System.arraycopy(pl, off, p, t + 20, len)
        var s = sum(src, 0, 4, 0) + sum(dst, 0, 4, 0) + 6 + l
        s = sum(p, t, l, s)
        p16(p, t + 16, fold(s))
        return p
    }

    fun udp(src: ByteArray, dst: ByteArray, sp: Int, dp: Int, pl: ByteArray, off: Int, len: Int): ByteArray {
        val l = 8 + len
        val p = ipHeader(20 + l, 17, src, dst)
        val t = 20
        p16(p, t, sp); p16(p, t + 2, dp); p16(p, t + 4, l)
        System.arraycopy(pl, off, p, t + 8, len)
        var s = sum(src, 0, 4, 0) + sum(dst, 0, 4, 0) + 17 + l
        s = sum(p, t, l, s)
        var c = fold(s)
        if (c == 0) c = 0xFFFF
        p16(p, t + 6, c)
        return p
    }
}

package com.onestar.weaknet.net

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PcapWriter(dir: File) {
    val file: File = File(dir, "skynet_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".pcap")
    private val out: BufferedOutputStream

    init {
        dir.mkdirs()
        out = BufferedOutputStream(FileOutputStream(file), 65536)
        le32(0xA1B2C3D4.toInt()); le16(2); le16(4); le32(0); le32(0); le32(65535); le32(101)
    }

    private fun le16(v: Int) { out.write(v and 0xFF); out.write((v ushr 8) and 0xFF) }
    private fun le32(v: Int) { le16(v and 0xFFFF); le16((v ushr 16) and 0xFFFF) }

    @Synchronized
    fun write(b: ByteArray, off: Int, len: Int) {
        try {
            val t = System.currentTimeMillis()
            le32((t / 1000).toInt()); le32(((t % 1000) * 1000).toInt()); le32(len); le32(len)
            out.write(b, off, len)
        } catch (_: Exception) {}
    }

    @Synchronized
    fun close() {
        try { out.flush(); out.close() } catch (_: Exception) {}
    }
}

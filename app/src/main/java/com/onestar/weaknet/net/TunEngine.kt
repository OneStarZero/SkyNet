package com.onestar.weaknet.net

import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.DatagramChannel
import java.nio.channels.SocketChannel
import java.util.Random
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

class TunEngine(private val vpn: VpnService, pfd: ParcelFileDescriptor, private val shaper: Shaper, private val pcap: PcapWriter? = null) {
    private val input = FileInputStream(pfd.fileDescriptor)
    private val output = FileOutputStream(pfd.fileDescriptor)
    private val pool = Executors.newCachedThreadPool()
    private val sched: ScheduledExecutorService = Executors.newScheduledThreadPool(2)
    private val tcp = ConcurrentHashMap<String, TcpFlow>()
    private val udp = ConcurrentHashMap<String, UdpFlow>()
    private val rnd = Random()
    @Volatile private var running = false

    companion object {
        const val FIN = 1; const val SYN = 2; const val RST = 4; const val PSH = 8; const val ACK = 16
        const val MSS = 1360
        const val P_TCP = 1; const val P_UDP = 2; const val P_DNS = 4
    }

    fun start() {
        running = true
        pool.execute { loop() }
        sched.scheduleWithFixedDelay({ sweep() }, 30, 30, TimeUnit.SECONDS)
    }

    fun stop() {
        running = false
        try { input.close() } catch (_: Exception) {}
        for (f in tcp.values) f.close()
        for (f in udp.values) f.close()
        pool.shutdownNow()
        sched.shutdownNow()
        pcap?.close()
    }

    private fun sweep() {
        val now = System.currentTimeMillis()
        for (f in tcp.values) if (now - f.lastActive > 120_000) f.close()
        for (f in udp.values) if (now - f.lastActive > 60_000) f.close()
    }

    @Synchronized
    private fun writeTun(p: ByteArray) {
        State.downBytes.addAndGet(p.size.toLong())
        pcap?.write(p, 0, p.size)
        try { output.write(p) } catch (_: Exception) {}
    }

    private fun loop() {
        val buf = ByteArray(32768)
        while (running) {
            val n = try { input.read(buf) } catch (e: Exception) { break }
            if (n <= 0) continue
            State.upBytes.addAndGet(n.toLong())
            pcap?.write(buf, 0, n)
            try { handle(buf, n) } catch (_: Exception) {}
        }
    }

    private fun ipStr(b: ByteArray) = "${b[0].toInt() and 0xFF}.${b[1].toInt() and 0xFF}.${b[2].toInt() and 0xFF}.${b[3].toInt() and 0xFF}"

    private fun handle(b: ByteArray, n: Int) {
        if ((b[0].toInt() ushr 4) != 4) return
        val ihl = (b[0].toInt() and 0x0F) * 4
        val proto = b[9].toInt() and 0xFF
        val total = minOf(Pkt.u16(b, 2), n)
        val src = b.copyOfRange(12, 16)
        val dst = b.copyOfRange(16, 20)
        if (proto == 6) handleTcp(b, ihl, total, src, dst)
        else if (proto == 17) handleUdp(b, ihl, total, src, dst)
    }

    private fun handleTcp(b: ByteArray, ihl: Int, total: Int, src: ByteArray, dst: ByteArray) {
        val t = ihl
        val sp = Pkt.u16(b, t); val dp = Pkt.u16(b, t + 2)
        val seq = Pkt.u32(b, t + 4); val ack = Pkt.u32(b, t + 8)
        val dataOff = ((b[t + 12].toInt() and 0xF0) ushr 4) * 4
        val flags = b[t + 13].toInt() and 0x3F
        val wnd = Pkt.u16(b, t + 14)
        val payOff = t + dataOff
        val payLen = total - payOff
        val key = "$sp>${ipStr(dst)}:$dp"
        val f = tcp[key]
        if ((flags and RST) != 0) { f?.close(); return }
        if ((flags and SYN) != 0 && (flags and ACK) == 0) {
            if (f == null) {
                if (shaper.matches(P_TCP, dst) && shaper.blockedDir(true)) return
                val nf = TcpFlow(key, src, sp, dst, dp, seq)
                tcp[key] = nf
                pool.execute { nf.connect() }
            }
            return
        }
        if (f == null) return
        if (f.on() && shaper.blockedDir(true)) return
        f.onPacket(seq, ack, flags, wnd, b, payOff, if (payLen > 0) payLen else 0)
    }

    private inner class TcpFlow(
        val key: String, val cIp: ByteArray, val cPort: Int, val sIp: ByteArray, val sPort: Int, clientIsn: Int
    ) {
        private var chan: SocketChannel? = null
        private val lane = Executors.newSingleThreadScheduledExecutor()
        @Volatile var lastActive = System.currentTimeMillis()
        @Volatile var closed = false
        @Volatile private var clientNext = clientIsn + 1
        private val serverIsn = rnd.nextInt()
        @Volatile private var serverSeq = serverIsn
        @Volatile private var clientAck = serverIsn + 1
        @Volatile private var clientWnd = 65535
        private var nextUp = 0L
        private var nextDown = 0L
        private var serverFin = false
        private var clientFin = false

        fun on(): Boolean = shaper.matches(P_TCP, sIp)

        private fun release(up: Boolean, bytes: Int): Long {
            if (!on()) return 0L
            synchronized(this) {
                val now = System.currentTimeMillis()
                var t = now + shaper.delay(up)
                if (shaper.lost(up)) t += shaper.rtoPenalty()
                val nf = if (up) nextUp else nextDown
                val end = maxOf(t, nf) + shaper.serialMs(up, bytes)
                if (up) nextUp = end else nextDown = end
                return maxOf(0L, end - now)
            }
        }

        private fun send(seq: Int, ack: Int, flags: Int, pl: ByteArray?, off: Int, len: Int) {
            writeTun(Pkt.tcp(sIp, cIp, sPort, cPort, seq, ack, flags, 65535, pl, off, len))
        }

        fun connect() {
            try {
                val ch = SocketChannel.open()
                vpn.protect(ch.socket())
                ch.socket().connect(InetSocketAddress(InetAddress.getByAddress(sIp), sPort), 8000)
                chan = ch
                val d = release(false, 0)
                if (d > 0) Thread.sleep(d)
                send(serverIsn, clientNext, SYN or ACK, null, 0, 0)
                serverSeq = serverIsn + 1
                readLoop(ch)
            } catch (e: Exception) {
                if (!closed) send(0, clientNext, RST or ACK, null, 0, 0)
                close()
            }
        }

        private fun readLoop(ch: SocketChannel) {
            val buf = ByteBuffer.allocate(8192)
            while (!closed) {
                buf.clear()
                val n = try { ch.read(buf) } catch (e: Exception) { -1 }
                if (n < 0) { sendFin(); return }
                if (n == 0) continue
                lastActive = System.currentTimeMillis()
                val arr = buf.array()
                var off = 0
                while (off < n && !closed) {
                    val len = minOf(MSS, n - off)
                    val d = release(false, len)
                    if (d > 0) Thread.sleep(d)
                    while (!closed && on() && shaper.blockedDir(false)) Thread.sleep(100)
                    while (!closed && (serverSeq - clientAck).toLong().and(0xFFFFFFFFL) + len > clientWnd) Thread.sleep(10)
                    if (closed) return
                    send(serverSeq, clientNext, PSH or ACK, arr, off, len)
                    serverSeq += len
                    off += len
                }
            }
        }

        private fun sendFin() {
            if (closed) return
            serverFin = true
            send(serverSeq, clientNext, FIN or ACK, null, 0, 0)
            serverSeq += 1
            sched.schedule({ close() }, 30, TimeUnit.SECONDS)
        }

        fun onPacket(seq: Int, ack: Int, flags: Int, wnd: Int, b: ByteArray, payOff: Int, payLen: Int) {
            if (closed) return
            lastActive = System.currentTimeMillis()
            if ((flags and ACK) != 0) {
                if (ack - clientAck > 0 && serverSeq - ack >= 0) clientAck = ack
                clientWnd = wnd
            }
            if (payLen > 0) {
                if (seq == clientNext) {
                    clientNext += payLen
                    send(serverSeq, clientNext, ACK, null, 0, 0)
                    val data = b.copyOfRange(payOff, payOff + payLen)
                    val d = release(true, payLen)
                    try {
                        lane.schedule({
                            try {
                                val bb = ByteBuffer.wrap(data)
                                val ch = chan
                                while (ch != null && bb.hasRemaining()) ch.write(bb)
                            } catch (e: Exception) { close() }
                        }, d, TimeUnit.MILLISECONDS)
                    } catch (e: Exception) {}
                } else {
                    send(serverSeq, clientNext, ACK, null, 0, 0)
                }
            }
            if ((flags and FIN) != 0 && clientNext == seq + payLen) {
                clientNext += 1
                clientFin = true
                send(serverSeq, clientNext, ACK, null, 0, 0)
                try {
                    lane.schedule({ try { chan?.socket()?.shutdownOutput() } catch (_: Exception) {} }, 0, TimeUnit.MILLISECONDS)
                } catch (e: Exception) {}
                if (serverFin) sched.schedule({ close() }, 5, TimeUnit.SECONDS)
            }
        }

        fun close() {
            if (closed) return
            closed = true
            tcp.remove(key)
            try { chan?.close() } catch (_: Exception) {}
            lane.shutdownNow()
        }
    }

    private fun handleUdp(b: ByteArray, ihl: Int, total: Int, src: ByteArray, dst: ByteArray) {
        val t = ihl
        val sp = Pkt.u16(b, t); val dp = Pkt.u16(b, t + 2)
        val len = total - t - 8
        if (len < 0) return
        val key = "$sp>${ipStr(dst)}:$dp"
        val bit = if (dp == 53) P_DNS else P_UDP
        val f = udp[key] ?: run {
            val nf = try { UdpFlow(key, src, sp, dst, dp, bit) } catch (e: Exception) { return }
            udp[key] = nf
            pool.execute { nf.readLoop() }
            nf
        }
        f.up(b.copyOfRange(t + 8, t + 8 + len))
    }

    private inner class UdpFlow(val key: String, val cIp: ByteArray, val cPort: Int, val sIp: ByteArray, val sPort: Int, val bit: Int) {
        fun on(): Boolean = shaper.matches(bit, sIp)
        private val ch: DatagramChannel = DatagramChannel.open()
        @Volatile var lastActive = System.currentTimeMillis()
        @Volatile var closed = false

        init {
            vpn.protect(ch.socket())
            ch.connect(InetSocketAddress(InetAddress.getByAddress(sIp), sPort))
        }

        fun up(data: ByteArray) {
            lastActive = System.currentTimeMillis()
            var d = 0L
            if (on()) {
                val h = shaper.udpHold(true)
                if (h < 0 || shaper.lost(true)) return
                d = h + shaper.delay(true) + shaper.serialMs(true, data.size)
            }
            sched.schedule({ try { ch.write(ByteBuffer.wrap(data)) } catch (_: Exception) {} }, d, TimeUnit.MILLISECONDS)
        }

        fun readLoop() {
            val buf = ByteBuffer.allocate(65535)
            while (!closed) {
                buf.clear()
                val n = try { ch.read(buf) } catch (e: Exception) { -1 }
                if (n < 0) break
                if (n == 0) continue
                lastActive = System.currentTimeMillis()
                var d = 0L
                if (on()) {
                    val h = shaper.udpHold(false)
                    if (h < 0 || shaper.lost(false)) continue
                    d = h + shaper.delay(false) + shaper.serialMs(false, n)
                }
                val data = buf.array().copyOf(n)
                val pkt = Pkt.udp(sIp, cIp, sPort, cPort, data, 0, n)
                try { sched.schedule({ writeTun(pkt) }, d, TimeUnit.MILLISECONDS) } catch (_: Exception) {}
            }
            close()
        }

        fun close() {
            if (closed) return
            closed = true
            udp.remove(key)
            try { ch.close() } catch (_: Exception) {}
        }
    }
}

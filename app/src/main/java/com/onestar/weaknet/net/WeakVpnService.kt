package com.onestar.weaknet.net

import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.ParcelFileDescriptor
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.ui.InfoOverlayService
import com.onestar.weaknet.ui.OverlayService

class WeakVpnService : VpnService() {
    private var pfd: ParcelFileDescriptor? = null
    private var engine: TunEngine? = null

    companion object {
        const val ACTION_START = "com.onestar.weaknet.START"
        const val ACTION_STOP = "com.onestar.weaknet.STOP"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Store.init(this)
        if (intent?.action == ACTION_STOP) { stopVpn(); stopSelf() } else startVpn()
        return START_NOT_STICKY
    }

    private fun startVpn() {
        if (State.running) return
        val b = Builder().setSession("SkyNetwork").setMtu(1500)
            .addAddress("10.8.0.2", 32).addRoute("0.0.0.0", 0)
            .addDnsServer("223.5.5.5").addDnsServer("114.114.114.114")
        try { b.addAddress("fd00:8::2", 128); b.addRoute("::", 0) } catch (_: Exception) {}
        var scoped = false
        for (pkg in Store.scopedPkgs()) {
            try { b.addAllowedApplication(pkg); scoped = true } catch (_: PackageManager.NameNotFoundException) {}
        }
        if (!scoped) { try { b.addDisallowedApplication(packageName) } catch (_: Exception) {} }
        val fd = b.establish() ?: return
        pfd = fd
        State.shaper.setIps(Store.ips)
        State.shaper.setProfile(Store.current())
        State.shaper.paused = false
        State.resetStats()
        var pcap: PcapWriter? = null
        if (Store.pcapOn) {
            val dir = externalCacheDir
            if (dir != null) { try { pcap = PcapWriter(dir) } catch (_: Exception) {} }
        }
        engine = TunEngine(this, fd, State.shaper, pcap).also { it.start() }
        State.running = true
        State.notifyChanged()
    }

    private fun stopVpn() {
        engine?.stop(); engine = null
        try { pfd?.close() } catch (_: Exception) {}
        pfd = null
        State.running = false
        stopService(Intent(this, OverlayService::class.java))
        stopService(Intent(this, InfoOverlayService::class.java))
        State.notifyChanged()
    }

    override fun onRevoke() { stopVpn(); super.onRevoke() }
    override fun onDestroy() { stopVpn(); super.onDestroy() }
}

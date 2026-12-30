package com.onestar.weaknet.data

import org.json.JSONArray
import org.json.JSONObject

data class Profile(
    val id: String,
    val name: String,
    val bwUp: Int = 0, val bwDown: Int = 0,
    val delayUp: Int = 0, val delayDown: Int = 0,
    val jitterUp: Int = 0, val jitterDown: Int = 0,
    val lossUp: Int = 0, val lossDown: Int = 0,
    val passUp: Int = 0, val passDown: Int = 0,
    val lossMsUp: Int = 0, val lossMsDown: Int = 0,
    val burstUp: Int = 0, val burstDown: Int = 0,
    val protocol: Int = 15,
    val delayModel: Int = 0,
    val lossModel: Int = 0
) {
    fun toArray() = intArrayOf(bwUp, bwDown, delayUp, delayDown, jitterUp, jitterDown, lossUp, lossDown,
        passUp, passDown, lossMsUp, lossMsDown, burstUp, burstDown)

    fun summary(): String {
        val l = ArrayList<String>()
        if (lossUp + lossDown > 0) l.add("丢包 ${lossUp}%/${lossDown}%")
        if (delayUp + delayDown > 0) l.add("延时 ${delayUp}/${delayDown}ms")
        if (bwUp > 0 || bwDown > 0) l.add("带宽 ${bwUp}/${bwDown}k")
        if (passUp > 0 && lossMsUp > 0 || passDown > 0 && lossMsDown > 0) l.add("连续丢包")
        if ((protocol and 7) != 7) {
            val ps = ArrayList<String>()
            if ((protocol and 1) != 0) ps.add("TCP")
            if ((protocol and 2) != 0) ps.add("UDP")
            if ((protocol and 4) != 0) ps.add("DNS")
            l.add(ps.joinToString("+"))
        }
        return if (l.isEmpty()) "不限制" else l.joinToString(" · ")
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name)
        put("v", JSONArray(toArray().toList()))
        put("protocol", protocol); put("dm", delayModel); put("lm", lossModel)
    }

    companion object {
        fun fromArray(id: String, name: String, a: IntArray, protocol: Int, dm: Int = 0, lm: Int = 0) = Profile(
            id, name, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7], a[8], a[9], a[10], a[11], a[12], a[13],
            protocol, dm, lm
        )

        fun fromJson(o: JSONObject): Profile {
            val arr = o.optJSONArray("v")
            val a = IntArray(14) { if (arr != null && it < arr.length()) arr.optInt(it) else 0 }
            return fromArray(o.optString("id", "c_0"), o.optString("name", "自定义"), a,
                o.optInt("protocol", 15), o.optInt("dm"), o.optInt("lm"))
        }
    }
}

object Presets {
    val all: List<Profile> = listOf(
        Profile("loss100", "100% 丢包", lossUp = 100, lossDown = 100),
        Profile("normal", "正常网络"),
        Profile("edge", "2G EDGE", bwUp = 200, bwDown = 240, delayUp = 400, delayDown = 400, jitterUp = 100, jitterDown = 100, lossUp = 2, lossDown = 2, delayModel = 2),
        Profile("3g", "3G", bwUp = 750, bwDown = 1500, delayUp = 150, delayDown = 150, jitterUp = 50, jitterDown = 50, lossUp = 1, lossDown = 1, delayModel = 1),
        Profile("weak4g", "弱 4G", bwUp = 1000, bwDown = 3000, delayUp = 80, delayDown = 80, jitterUp = 40, jitterDown = 40, lossUp = 2, lossDown = 2, delayModel = 1),
        Profile("weakwifi", "弱 WiFi", delayUp = 60, delayDown = 60, jitterUp = 60, jitterDown = 60, lossUp = 5, lossDown = 5, lossModel = 1),
        Profile("subway", "地铁", delayUp = 200, delayDown = 200, jitterUp = 150, jitterDown = 150, lossUp = 10, lossDown = 10,
            passUp = 8000, passDown = 8000, lossMsUp = 2000, lossMsDown = 2000, lossModel = 1),
        Profile("elevator", "电梯", bwUp = 64, bwDown = 128, delayUp = 500, delayDown = 500, jitterUp = 300, jitterDown = 300, lossUp = 30, lossDown = 30, lossModel = 1),
        Profile("video", "高清视频标准", bwDown = 2500, delayUp = 40, delayDown = 40),
        Profile("highrtt", "高延迟 1000ms", delayUp = 1000, delayDown = 1000, jitterUp = 100, jitterDown = 100, delayModel = 2),
        Profile("loss30", "高丢包 30%", delayUp = 50, delayDown = 50, lossUp = 30, lossDown = 30),
        Profile("flap", "周期断网 5s/5s", passUp = 5000, passDown = 5000, lossMsUp = 5000, lossMsDown = 5000),
        Profile("dnsfail", "DNS 失效", lossUp = 100, lossDown = 100, protocol = 4),
        Profile("udpblock", "UDP 不可用", lossUp = 100, lossDown = 100, protocol = 2),
        Profile("up32", "上行限速 32kbps", bwUp = 32),
        Profile("down64", "下行限速 64kbps", bwDown = 64)
    )
}

package com.onestar.weaknet.data

import org.json.JSONObject

data class Profile(
    val id: String,
    val name: String,
    val delayUp: Int = 0,
    val delayDown: Int = 0,
    val jitter: Int = 0,
    val lossUp: Int = 0,
    val lossDown: Int = 0,
    val bwUp: Int = 0,
    val bwDown: Int = 0,
    val cutOn: Int = 0,
    val cutOff: Int = 0,
    val blackhole: Boolean = false
) {
    fun summary(): String {
        if (blackhole) return "100% 丢包,完全断网"
        val l = ArrayList<String>()
        if (delayUp + delayDown > 0) l.add("延迟 上${delayUp}/下${delayDown}ms")
        if (jitter > 0) l.add("抖动 ±${jitter}ms")
        if (lossUp + lossDown > 0) l.add("丢包 上${lossUp}%/下${lossDown}%")
        if (bwUp > 0 || bwDown > 0) l.add("限速 上${fmt(bwUp)}/下${fmt(bwDown)}")
        if (cutOn > 0 && cutOff > 0) l.add("通${cutOn / 1000.0}s断${cutOff / 1000.0}s")
        return if (l.isEmpty()) "不限制" else l.joinToString(" · ")
    }

    private fun fmt(k: Int) = if (k <= 0) "不限" else "${k}kbps"

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name)
        put("delayUp", delayUp); put("delayDown", delayDown); put("jitter", jitter)
        put("lossUp", lossUp); put("lossDown", lossDown)
        put("bwUp", bwUp); put("bwDown", bwDown)
        put("cutOn", cutOn); put("cutOff", cutOff); put("blackhole", blackhole)
    }

    companion object {
        fun fromJson(o: JSONObject) = Profile(
            o.optString("id", "custom"), o.optString("name", "自定义"),
            o.optInt("delayUp"), o.optInt("delayDown"), o.optInt("jitter"),
            o.optInt("lossUp"), o.optInt("lossDown"),
            o.optInt("bwUp"), o.optInt("bwDown"),
            o.optInt("cutOn"), o.optInt("cutOff"), o.optBoolean("blackhole")
        )
    }
}

object Presets {
    val customDefault = Profile("custom", "自定义", delayUp = 100, delayDown = 100)

    val all: List<Profile> = listOf(
        Profile("normal", "正常网络"),
        Profile("edge", "2G EDGE", 400, 400, 100, 2, 2, 200, 240),
        Profile("3g", "3G", 150, 150, 50, 1, 1, 750, 1500),
        Profile("weak4g", "弱 4G", 80, 80, 40, 2, 2, 1000, 3000),
        Profile("weakwifi", "弱 WiFi", 60, 60, 60, 5, 5),
        Profile("subway", "地铁", 200, 200, 150, 10, 10, 0, 0, 8000, 2000),
        Profile("elevator", "电梯", 500, 500, 300, 30, 30, 64, 128),
        Profile("highrtt", "高延迟 1000ms", 1000, 1000, 100),
        Profile("loss30", "高丢包 30%", 50, 50, 20, 30, 30),
        Profile("flap", "周期断网 5s/5s", 0, 0, 0, 0, 0, 0, 0, 5000, 5000),
        Profile("up32", "上行限速 32kbps", bwUp = 32),
        Profile("down64", "下行限速 64kbps", bwDown = 64),
        Profile("blackhole", "100% 丢包(断网)", blackhole = true)
    )
}

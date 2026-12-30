package com.onestar.weaknet.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Updater {
    const val REPO = "OneStarZero/SkyNetwork"
    const val REPO_URL = "https://github.com/$REPO"

    class Res(val status: Int, val tag: String = "", val notes: String = "", val url: String = "")

    fun version(c: Context): String = try {
        c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "0"
    } catch (e: Exception) { "0" }

    private fun nums(s: String): List<Int> {
        val m = Regex("\\d+(\\.\\d+)*").find(s) ?: return listOf(0)
        return m.value.split(".").map { it.toIntOrNull() ?: 0 }
    }

    private fun newer(remote: String, local: String): Boolean {
        val a = nums(remote); val b = nums(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun check(c: Context, cb: (Res) -> Unit) {
        val local = version(c)
        val main = Handler(Looper.getMainLooper())
        Thread {
            val res = try {
                val conn = URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection
                conn.connectTimeout = 8000; conn.readTimeout = 8000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "SkyNetwork")
                val code = conn.responseCode
                if (code == 404) Res(3)
                else if (code != 200) Res(0)
                else {
                    val o = JSONObject(conn.inputStream.bufferedReader().readText())
                    val tag = o.optString("tag_name")
                    val url = o.optString("html_url", REPO_URL)
                    val notes = o.optString("body")
                    if (tag.isEmpty()) Res(3) else if (newer(tag, local)) Res(2, tag, notes, url) else Res(1, tag, notes, url)
                }
            } catch (e: Exception) { Res(0) }
            main.post { cb(res) }
        }.start()
    }
}

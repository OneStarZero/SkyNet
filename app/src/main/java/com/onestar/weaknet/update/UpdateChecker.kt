package com.onestar.weaknet.update

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

data class UpdateInfo(
    val hasUpdate: Boolean,
    val currentVersion: String,
    val latestTag: String,
    val releaseUrl: String,
    val releaseNotes: String
)

sealed class UpdateResult {
    data class Success(val info: UpdateInfo) : UpdateResult()
    data class Error(val message: String) : UpdateResult()
}

object UpdateChecker {

    const val REPO = "OneStarZero/SkyNet"
    const val REPO_URL = "https://github.com/$REPO"
    private const val API_URL = "https://api.github.com/repos/$REPO/releases/latest"
    private const val RELEASES_URL = "$REPO_URL/releases"

    private val checking = AtomicBoolean(false)

    fun version(c: Context): String = try {
        c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "0"
    } catch (e: Exception) { "0" }

    fun check(currentVersion: String): UpdateResult {
        if (!checking.compareAndSet(false, true)) {
            return UpdateResult.Error("正在检查更新，请稍候")
        }
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                useCaches = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SkyNet")
            }

            val code = conn.responseCode
            if (code != 200) {
                runCatching { conn.errorStream?.close() }
                return UpdateResult.Error(
                    when (code) {
                        404 -> "仓库暂无发布版本"
                        403, 429 -> "请求过于频繁，请稍后再试"
                        else -> "HTTP $code"
                    }
                )
            }

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim().removePrefix("v")
            if (tag.isEmpty()) return UpdateResult.Error("解析版本失败")

            val htmlUrl = json.optString("html_url", "").trim().ifBlank { RELEASES_URL }
            val notes = json.optString("body", "").trim()

            return UpdateResult.Success(
                UpdateInfo(
                    hasUpdate = compareVersion(tag, currentVersion) > 0,
                    currentVersion = currentVersion,
                    latestTag = tag,
                    releaseUrl = htmlUrl,
                    releaseNotes = notes
                )
            )
        } catch (t: Throwable) {
            return UpdateResult.Error(t.message ?: "网络错误")
        } finally {
            checking.set(false)
            runCatching { conn?.disconnect() }
        }
    }

    /**
     * 比较版本号：仅按数字段逐段比较，非数字后缀（如 alpha/beta）忽略。
     * 例如 0.0.2 > 0.0.1-alpha，0.0.1-alpha 与 0.0.1 视为相同数字版本。
     */
    private fun compareVersion(a: String, b: String): Int {
        var ia = 0
        var ib = 0
        val na = a.length
        val nb = b.length

        while (ia < na || ib < nb) {
            while (ia < na && (a[ia] < '0' || a[ia] > '9')) ia++
            while (ib < nb && (b[ib] < '0' || b[ib] > '9')) ib++

            var va = 0
            var hasA = false
            while (ia < na && a[ia] in '0'..'9') {
                hasA = true
                va = va * 10 + (a[ia] - '0')
                ia++
            }

            var vb = 0
            var hasB = false
            while (ib < nb && b[ib] in '0'..'9') {
                hasB = true
                vb = vb * 10 + (b[ib] - '0')
                ib++
            }

            if (!hasA && !hasB) break
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}

package com.onestar.weaknet.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

object Store {
    private lateinit var sp: SharedPreferences

    fun init(c: Context) {
        if (!::sp.isInitialized) sp = c.applicationContext.getSharedPreferences("skynet", Context.MODE_PRIVATE)
    }

    var selectedId: String
        get() = sp.getString("sel", "loss100") ?: "loss100"
        set(v) { sp.edit().putString("sel", v).apply() }

    var cat: Int
        get() = sp.getInt("cat", 0)
        set(v) { sp.edit().putInt("cat", v).apply() }

    var pkgs: String
        get() = sp.getString("pkgs", "") ?: ""
        set(v) { sp.edit().putString("pkgs", v).apply() }

    fun pkgList(): List<String> = pkgs.split("|").filter { it.isNotBlank() }

    fun scopedPkgs(): List<String> = pkgList()

    var ips: String
        get() = sp.getString("ips", "") ?: ""
        set(v) { sp.edit().putString("ips", v).apply() }

    var dark: Boolean
        get() = sp.getBoolean("dark", true)
        set(v) { sp.edit().putBoolean("dark", v).apply() }

    var overlayOn: Boolean
        get() = sp.getBoolean("overlay", true)
        set(v) { sp.edit().putBoolean("overlay", v).apply() }

    var infoOn: Boolean
        get() = sp.getBoolean("info", true)
        set(v) { sp.edit().putBoolean("info", v).apply() }

    var autoUpdate: Boolean
        get() = sp.getBoolean("autoUpdate", true)
        set(v) { sp.edit().putBoolean("autoUpdate", v).apply() }

    var ignoredVersion: String
        get() = sp.getString("ignoredVersion", "") ?: ""
        set(v) { sp.edit().putString("ignoredVersion", v).apply() }

    var pcapOn: Boolean
        get() = sp.getBoolean("pcap", false)
        set(v) { sp.edit().putBoolean("pcap", v).apply() }

    fun customs(): List<Profile> {
        val s = sp.getString("customs", null) ?: return emptyList()
        return try {
            val a = JSONArray(s)
            (0 until a.length()).map { Profile.fromJson(a.getJSONObject(it)) }
        } catch (e: Exception) { emptyList() }
    }

    fun saveCustoms(l: List<Profile>) {
        val a = JSONArray()
        for (p in l) a.put(p.toJson())
        sp.edit().putString("customs", a.toString()).apply()
    }

    fun isCustom(id: String) = customs().any { it.id == id }

    fun profiles(): List<Profile> = Presets.all + customs()

    fun current(): Profile = profiles().firstOrNull { it.id == selectedId } ?: Presets.all[0]
}

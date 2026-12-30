package com.onestar.weaknet.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

object Store {
    private lateinit var sp: SharedPreferences

    fun init(c: Context) {
        if (!::sp.isInitialized) sp = c.applicationContext.getSharedPreferences("skynet", Context.MODE_PRIVATE)
    }

    var selectedId: String
        get() = sp.getString("sel", "loss100") ?: "loss100"
        set(v) { sp.edit().putString("sel", v).apply() }

    var pkgs: String
        get() = sp.getString("pkgs", "") ?: ""
        set(v) { sp.edit().putString("pkgs", v).apply() }

    fun pkgList(): List<String> = pkgs.split("|").filter { it.isNotBlank() }

    var ips: String
        get() = sp.getString("ips", "") ?: ""
        set(v) { sp.edit().putString("ips", v).apply() }

    var dark: Boolean
        get() = sp.getBoolean("dark", true)
        set(v) { sp.edit().putBoolean("dark", v).apply() }

    var overlayOn: Boolean
        get() = sp.getBoolean("overlay", true)
        set(v) { sp.edit().putBoolean("overlay", v).apply() }

    fun custom(): Profile {
        val s = sp.getString("custom", null) ?: return Presets.customDefault
        return try { Profile.fromJson(JSONObject(s)) } catch (e: Exception) { Presets.customDefault }
    }

    fun saveCustom(p: Profile) { sp.edit().putString("custom", p.toJson().toString()).apply() }

    fun profiles(): List<Profile> = Presets.all + custom()

    fun current(): Profile = profiles().firstOrNull { it.id == selectedId } ?: Presets.all[0]
}

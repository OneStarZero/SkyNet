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
        get() = sp.getString("sel", "normal") ?: "normal"
        set(v) { sp.edit().putString("sel", v).apply() }

    var targetPkg: String?
        get() = sp.getString("pkg", null)
        set(v) { sp.edit().putString("pkg", v).apply() }

    fun custom(): Profile {
        val s = sp.getString("custom", null) ?: return Presets.customDefault
        return try { Profile.fromJson(JSONObject(s)) } catch (e: Exception) { Presets.customDefault }
    }

    fun saveCustom(p: Profile) { sp.edit().putString("custom", p.toJson().toString()).apply() }

    fun profiles(): List<Profile> = Presets.all + custom()

    fun current(): Profile = profiles().firstOrNull { it.id == selectedId } ?: Presets.all[0]
}

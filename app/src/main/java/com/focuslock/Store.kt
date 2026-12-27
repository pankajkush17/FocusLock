package com.focuslock

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

data class Reason(val time: Long, val label: String, val text: String)

/** Everything FocusLock remembers. It stays in the app's private storage. */
class Store(context: Context) {
    val prefs: SharedPreferences = context.getSharedPreferences("focuslock", Context.MODE_PRIVATE)
    private val defaultAllowed by lazy { AppCatalog.defaultAllowed(context) }

    var endsAt: Long
        get() = prefs.getLong("endsAt", 0)
        set(value) = prefs.edit { putLong("endsAt", value) }

    var minutes: Int
        get() = prefs.getInt("minutes", 60)
        set(value) = prefs.edit { putInt("minutes", value) }

    var allowedApps: Set<String>
        get() = prefs.getStringSet("allowedApps", null)?.toSet() ?: defaultAllowed
        set(value) = prefs.edit { putStringSet("allowedApps", value) }

    var blockedSites: Set<String>
        get() = prefs.getStringSet("blockedSites", null)?.toSet() ?: DEFAULT_SITES
        set(value) = prefs.edit { putStringSet("blockedSites", value) }

    /** The Do Not Disturb settings to put back after a session, or null when they are untouched. */
    var savedQuietMode: String?
        get() = prefs.getString("savedQuietMode", null)
        set(value) = prefs.edit { putString("savedQuietMode", value) }

    private val unlocks: Map<String, Long>
        get() = JSONObject(prefs.getString("unlocks", null) ?: "{}").let { json ->
            json.keys().asSequence().associateWith { json.getLong(it) }
        }

    val rules get() = FocusRules(endsAt, allowedApps, blockedSites, unlocks)

    val reasons: List<Reason>
        get() = JSONArray(prefs.getString("reasons", null) ?: "[]").let { json ->
            List(json.length()) { i ->
                json.getJSONObject(i).run { Reason(getLong("time"), getString("label"), getString("text")) }
            }
        }

    fun unlock(target: Target, until: Long) =
        prefs.edit { putString("unlocks", JSONObject(unlocks + (target.key to until)).toString()) }

    fun clearUnlocks() = prefs.edit { remove("unlocks") }

    fun addReason(reason: Reason) {
        val json = JSONArray()
        (listOf(reason) + reasons).take(MAX_REASONS).forEach {
            json.put(JSONObject().put("time", it.time).put("label", it.label).put("text", it.text))
        }
        prefs.edit { putString("reasons", json.toString()) }
    }

    private companion object {
        const val MAX_REASONS = 300
        val DEFAULT_SITES =
            setOf("instagram.com", "youtube.com", "facebook.com", "reddit.com", "x.com", "twitter.com")
    }
}

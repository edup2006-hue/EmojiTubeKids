package com.emojitube.kids.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

class Prefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("emojitube_prefs", Context.MODE_PRIVATE)

    // ---------- Configurações simples ----------

    var apiKey: String
        get() = sp.getString(KEY_API, "") ?: ""
        set(value) {
            sp.edit().putString(KEY_API, value.trim()).apply()
        }

    var safeSearch: Boolean
        get() = sp.getBoolean(KEY_SAFE, true)
        set(value) {
            sp.edit().putBoolean(KEY_SAFE, value).apply()
        }

    var speakEmoji: Boolean
        get() = sp.getBoolean(KEY_SPEAK, true)
        set(value) {
            sp.edit().putBoolean(KEY_SPEAK, value).apply()
        }

    var compatPlayer: Boolean
        get() = sp.getBoolean(KEY_COMPAT, false)
        set(value) {
            sp.edit().putBoolean(KEY_COMPAT, value).apply()
        }

    var guideSeen: Boolean
        get() = sp.getBoolean(KEY_GUIDE, false)
        set(value) {
            sp.edit().putBoolean(KEY_GUIDE, value).apply()
        }

    // ---------- Histórico ----------

    fun history(): List<String> {
        val raw = sp.getString(KEY_HISTORY, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<String>()
            for (i in 0 until arr.length()) out.add(arr.getString(i))
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveHistory(list: List<String>) {
        val arr = JSONArray()
        for (s in list) arr.put(s)
        sp.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    // ---------- Uso dos emojis ----------

    private val usage: MutableMap<String, Int> = loadUsage()

    private fun loadUsage(): MutableMap<String, Int> {
        val map = HashMap<String, Int>()
        try {
            val obj = JSONObject(sp.getString(KEY_USAGE, "{}") ?: "{}")
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optInt(k, 0)
            }
        } catch (e: Exception) {
            // ignora dados corrompidos
        }
        return map
    }

    private fun saveUsage() {
        val obj = JSONObject()
        for ((k, v) in usage) obj.put(k, v)
        sp.edit().putString(KEY_USAGE, obj.toString()).apply()
    }

    fun incrementUsage(emoji: String) {
        usage[emoji] = (usage[emoji] ?: 0) + 1
        saveUsage()
    }

    fun topUsed(n: Int): List<String> =
        usage.entries.sortedByDescending { it.value }.take(n).map { it.key }

    fun resetUsage() {
        usage.clear()
        saveUsage()
    }

    // ---------- PIN ----------

    fun hasPin(): Boolean = sp.contains(KEY_PIN_HASH)

    fun setPin(pin: String) {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val salt = toHex(saltBytes)
        sp.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash(salt, pin))
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        val salt = sp.getString(KEY_PIN_SALT, "") ?: ""
        val saved = sp.getString(KEY_PIN_HASH, "") ?: ""
        return MessageDigest.isEqual(hash(salt, pin).toByteArray(), saved.toByteArray())
    }

    fun clearPin() {
        sp.edit().remove(KEY_PIN_HASH).remove(KEY_PIN_SALT).apply()
    }

    private fun hash(salt: String, pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return toHex(md.digest((salt + pin).toByteArray(Charsets.UTF_8)))
    }

    private fun toHex(bytes: ByteArray): String {
        val sb = StringBuilder()
        for (b in bytes) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    private companion object {
        const val KEY_API = "api_key"
        const val KEY_SAFE = "safe_search"
        const val KEY_SPEAK = "speak_emoji"
        const val KEY_COMPAT = "compat_player"
        const val KEY_GUIDE = "guide_seen"
        const val KEY_HISTORY = "history"
        const val KEY_USAGE = "usage"
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_PIN_SALT = "pin_salt"
    }
}

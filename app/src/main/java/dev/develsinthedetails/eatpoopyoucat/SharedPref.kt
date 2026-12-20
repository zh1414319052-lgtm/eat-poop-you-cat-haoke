package dev.develsinthedetails.eatpoopyoucat

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import java.util.UUID

object SharedPref {
    private var mSharedPref: SharedPreferences? = null
    const val PLAYER_ID = "PLAYER_ID"
    const val USE_NICKNAMES = "USE_NICKNAMES"
    const val NICKNAME = "NICKNAME"
    const val PASS_PRIVACY_SHIELD = "PASS_PRIVACY_SHIELD"
    const val TURN_LIMIT = "TURN_LIMIT"
    const val TURN_TIMEOUT_SECONDS = "TURN_TIMEOUT_SECONDS"
    const val PRESET_ROSTER = "PRESET_ROSTER"
    const val SHOW_GRID_GUIDE = "SHOW_GRID_GUIDE"
    const val LAN_PLAYER_NAME = "LAN_PLAYER_NAME"

    fun init(context: Context) {
        if (mSharedPref == null) {
            mSharedPref = context.applicationContext
                .getSharedPreferences(context.packageName, Activity.MODE_PRIVATE)
        }
    }

    fun useNicknames(): Boolean {
        return read(USE_NICKNAMES, false.toString()).toBoolean()
    }

    fun passPrivacyShieldEnabled(): Boolean {
        return read(PASS_PRIVACY_SHIELD, true.toString()).toBoolean()
    }

    fun setPassPrivacyShieldEnabled(enabled: Boolean) {
        write(PASS_PRIVACY_SHIELD, enabled.toString())
    }

    fun turnLimit(): Int {
        return read(TURN_LIMIT, "0")?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    }

    fun setTurnLimit(limit: Int) {
        write(TURN_LIMIT, limit.coerceAtLeast(0).toString())
    }

    fun turnTimeoutSeconds(): Int {
        return read(TURN_TIMEOUT_SECONDS, "0")?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    }

    fun setTurnTimeoutSeconds(seconds: Int) {
        write(TURN_TIMEOUT_SECONDS, seconds.coerceAtLeast(0).toString())
    }

    fun presetRoster(): List<String> {
        val raw = read(PRESET_ROSTER, "").orEmpty()
        return raw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun setPresetRoster(names: List<String>) {
        val cleaned = names.map { it.trim() }.filter { it.isNotEmpty() }
        write(PRESET_ROSTER, cleaned.joinToString("\n"))
    }

    fun showGridGuide(): Boolean {
        return read(SHOW_GRID_GUIDE, false.toString()).toBoolean()
    }

    fun setShowGridGuide(show: Boolean) {
        write(SHOW_GRID_GUIDE, show.toString())
    }

    fun playerId(): UUID {
        var result: String? = read(PLAYER_ID, null)
        if (result == null) {
            result = UUID.randomUUID().toString()
            write(PLAYER_ID, result)
        }
        return UUID.fromString(result)
    }

    fun read(key: String, defValue: String?): String? {
        return mSharedPref?.getString(key, defValue) ?: defValue
    }

    fun write(key: String, value: String?) {
        val prefs = mSharedPref ?: return
        prefs.edit().putString(key, value).apply()
    }
}

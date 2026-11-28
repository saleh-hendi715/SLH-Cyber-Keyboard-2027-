package com.slh.keyboard

import android.content.Context

data class SLHTheme(
    val id: String,
    val name: String,
    val bgHex: String,
    val keyHex: String,
    val fnHex: String,
    val textHex: String,
    val accentHex: String,
    val goldHex: String,
    val isLight: Boolean = false
)

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("slh_cyber_2027_prefs", Context.MODE_PRIVATE)

    companion object {
        val THEMES = listOf(
            SLHTheme("cyber_blue", "Cyber Blue", "#090D12", "#162030", "#213046", "#F1F5F9", "#00C8FF", "#D4AF37"),
            SLHTheme("luxury_gold", "Luxury Gold", "#0C0A07", "#221C12", "#332919", "#FEF9E7", "#D4AF37", "#FDE047"),
            SLHTheme("midnight", "Midnight Black", "#020408", "#111620", "#1A2230", "#E2E8F0", "#38BDF8", "#D4AF37"),
            SLHTheme("neon_purple", "Neon Purple", "#0E0718", "#221338", "#331C54", "#F5F3FF", "#A855F7", "#FBBF24"),
            SLHTheme("emerald", "Emerald Green", "#061813", "#0E2D24", "#153E32", "#ECFDF5", "#10B981", "#D4AF37"),
            SLHTheme("titanium", "Titanium Silver", "#11161E", "#27303E", "#374354", "#F8FAFC", "#CBD5E1", "#E2E8F0"),
            SLHTheme("glass_white", "Glass White", "#E8EEF5", "#FFFFFF", "#D5E0EC", "#0F172A", "#0284C7", "#B45309", true),
            SLHTheme("hacker", "Hacker Edition", "#020904", "#071F10", "#0C3019", "#4ADE80", "#00FF66", "#22C55E")
        )
    }

    var themeId: String
        get() = prefs.getString("theme_id", "cyber_blue") ?: "cyber_blue"
        set(value) = prefs.edit().putString("theme_id", value).apply()

    fun getCurrentTheme(): SLHTheme = THEMES.find { it.id == themeId } ?: THEMES[0]

    fun cycleNextTheme(): SLHTheme {
        val idx = THEMES.indexOfFirst { it.id == themeId }.let { if (it < 0) 0 else it }
        val next = THEMES[(idx + 1) % THEMES.size]
        themeId = next.id
        return next
    }

    var showNumRow: Boolean
        get() = prefs.getBoolean("show_num_row", false)
        set(value) = prefs.edit().putBoolean("show_num_row", value).apply()

    var predictionsEnabled: Boolean
        get() = prefs.getBoolean("predictions_enabled", true)
        set(value) = prefs.edit().putBoolean("predictions_enabled", value).apply()

    var autoCorrectEnabled: Boolean
        get() = prefs.getBoolean("autocorrect_enabled", true)
        set(value) = prefs.edit().putBoolean("autocorrect_enabled", value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(value) = prefs.edit().putBoolean("sound_enabled", value).apply()

    var vibrateEnabled: Boolean
        get() = prefs.getBoolean("vibrate_enabled", true)
        set(value) = prefs.edit().putBoolean("vibrate_enabled", value).apply()

    var incognitoMode: Boolean
        get() = prefs.getBoolean("incognito_mode", false)
        set(value) = prefs.edit().putBoolean("incognito_mode", value).apply()

    var signature: String
        get() = prefs.getString("signature", "— SLH KEYBOARD 2027 ✦") ?: "— SLH KEYBOARD 2027 ✦"
        set(value) = prefs.edit().putString("signature", value).apply()
}

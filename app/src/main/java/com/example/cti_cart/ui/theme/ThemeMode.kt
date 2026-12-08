package com.example.cti_cart.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

/** Persists the System / Light / Dark choice in SharedPreferences. */
object ThemePrefs {
    private const val FILE = "cti_ui_prefs"
    private const val KEY = "theme_mode"

    var mode by mutableStateOf(ThemeMode.SYSTEM)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        val saved = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
        mode = ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM
        loaded = true
    }

    fun set(context: Context, newMode: ThemeMode) {
        mode = newMode
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, newMode.name).apply()
    }

    fun next(context: Context) {
        val all = ThemeMode.entries
        set(context, all[(all.indexOf(mode) + 1) % all.size])
    }
}

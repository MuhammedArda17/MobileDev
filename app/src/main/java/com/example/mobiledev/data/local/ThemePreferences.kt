package com.example.mobiledev.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Welk thema de gebruiker gekozen heeft (G4). */
enum class ThemeMode(val value: String) {
    SYSTEM("system"), // volgt de instelling van het toestel
    LIGHT("light"),
    DARK("dark");

    companion object {
        /** Zet de bewaarde tekst weer om naar een ThemeMode. Leeg of onbekend: SYSTEM (het toestel beslist). */
        fun fromValue(value: String?): ThemeMode = entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

/** Moet de app nu donker zijn? SYSTEM volgt de instelling van het toestel. */
fun ThemeMode.isDark(systemIsDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemIsDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Bewaart het gekozen thema in SharedPreferences, zodat het een herstart van de app overleeft.
 * [mode] is een StateFlow: verandert de gebruiker het thema, dan past de hele app zich meteen aan.
 * Eén keer [init] oproepen bij het opstarten (in MainActivity), VOOR het eerste scherm getoond wordt.
 */
object ThemePreferences {
    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_MODE = "theme_mode"

    private var prefs: SharedPreferences? = null
    private val _mode = MutableStateFlow(ThemeMode.SYSTEM)
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    /** Leest de bewaarde keuze in uit SharedPreferences. Eén keer oproepen in MainActivity.onCreate, vóór het eerste scherm. */
    fun init(context: Context) {
        val preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = preferences
        _mode.value = ThemeMode.fromValue(preferences.getString(KEY_MODE, null))
    }

    /** Bewaart de nieuwe keuze en meldt ze meteen aan de hele app via [mode]. */
    fun set(mode: ThemeMode) {
        prefs?.edit()?.putString(KEY_MODE, mode.value)?.apply()
        _mode.value = mode
    }
}

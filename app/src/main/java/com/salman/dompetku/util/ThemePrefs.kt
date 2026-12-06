package com.salman.dompetku.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** Menyimpan pilihan mode gelap. Sebelum pernah diubah, mengikuti pengaturan sistem. */
object ThemePrefs {
    private const val FILE = "settings"
    private const val KEY = "night_mode"

    fun apply(context: Context) {
        val mode = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getInt(KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun setDark(context: Context, dark: Boolean) {
        val mode = if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putInt(KEY, mode).apply()
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
package vinz.studio.autolockdevice.ui

import android.content.Context

internal enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    fun save(context: Context) {
        prefs(context).edit().putString(KEY, name).apply()
    }

    companion object {
        private const val KEY = "theme_mode"

        fun load(context: Context): ThemeMode {
            val saved = prefs(context).getString(KEY, null)
            return entries.firstOrNull { it.name == saved } ?: SYSTEM
        }

        private fun prefs(context: Context) =
            context.createDeviceProtectedStorageContext().getSharedPreferences("lock", Context.MODE_PRIVATE)
    }
}

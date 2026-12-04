package vinz.studio.autolockdevice.i18n

import android.app.Application
import android.content.Context
import java.util.Locale

/**
 * Two languages, so strings live next to each other in code: tr("Kunci sekarang", "Lock now").
 * ponytail: no strings.xml. Move to resources if a third language or translators come along.
 */
enum class AppLanguage { SYSTEM, INDONESIAN, ENGLISH }

object Lang {
    /** Read on every tr() call; Indonesian until [load] runs (keeps JVM unit tests deterministic). */
    @Volatile
    var english = false
        private set

    private fun prefs(c: Context) =
        c.createDeviceProtectedStorageContext().getSharedPreferences("lock", Context.MODE_PRIVATE)

    fun setting(c: Context) =
        AppLanguage.entries.getOrElse(prefs(c).getInt("language", 0)) { AppLanguage.SYSTEM }

    fun load(c: Context) {
        english = when (setting(c)) {
            AppLanguage.ENGLISH -> true
            AppLanguage.INDONESIAN -> false
            AppLanguage.SYSTEM -> Locale.getDefault().language !in setOf("in", "id")
        }
    }

    /** Callers recreate the activity afterwards so every screen is rebuilt in the new language. */
    fun set(c: Context, language: AppLanguage) {
        prefs(c).edit().putInt("language", language.ordinal).commit()
        load(c)
    }

    /** For unit tests only. */
    fun forceEnglish(on: Boolean) {
        english = on
    }
}

fun tr(indonesian: String, english: String) = if (Lang.english) english else indonesian

/** Locale for dates (day/month names) matching the chosen language. */
val appLocale: Locale get() = if (Lang.english) Locale.ENGLISH else Locale.forLanguageTag("id-ID")

/** Loads the language before any activity, service or receiver builds a string. */
class AutoLockApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Lang.load(this)
    }
}

package dev.vis.weather.data

import android.app.Activity
import android.app.Application
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import dev.vis.weather.BuildConfig
import java.text.Collator
import java.util.Locale

/**
 * The language picked in Settings. Android 13 and newer keep it themselves (and show it in the phone's settings too).
 * Before that the app remembers it, and puts it on its own resources: [apply] for the application, which widgets and
 * notifications use, and [override] for every activity.
 */
object AppLanguage {
    private const val KEY = "tag"
    private val native = Build.VERSION.SDK_INT >= 33

    /** Every language the app is translated into, by its own name. Follows the values-xx folders. */
    val all: List<Locale> by lazy {
        BuildConfig.LANGUAGES.split(',').map(Locale::forLanguageTag).sortedWith(compareBy(Collator.getInstance(Locale.ROOT)) { name(it) })
    }

    /** "Deutsch", "Português (Brasil)": a language in that language. */
    fun name(locale: Locale): String {
        // The script says more than the country here: Simplified, not "China".
        val shown = if (locale.toLanguageTag() == "zh-CN") Locale.forLanguageTag("zh-Hans") else locale
        return shown.getDisplayName(shown).replaceFirstChar { if (it.isLowerCase()) it.titlecase(shown) else it.toString() }
    }

    /** The picked language, or null when the app follows the phone. */
    fun chosen(context: Context): Locale? =
        if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).applicationLocales.let { if (it.isEmpty) null else it[0] }
        else stored(context)

    /** The phone's own language, whatever the app is set to. */
    fun system(context: Context): Locale = systemLocales(context)[0]

    fun choose(activity: Activity, language: Locale?) {
        val locale = language?.let { withRegion(it, systemLocales(activity).toList()) }
        if (Build.VERSION.SDK_INT >= 33) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales = if (locale == null) LocaleList.getEmptyLocaleList() else LocaleList(locale)
            return
        }
        prefs(activity).edit().apply { if (locale == null) remove(KEY) else putString(KEY, locale.toLanguageTag()) }.commit()
        activity.application.onConfigurationChanged(activity.application.resources.configuration)
        activity.recreate()
    }

    /** Before Android 13: puts the language on the application. Android undoes it with every configuration change. */
    @Suppress("DEPRECATION")
    fun apply(app: Application) {
        if (native) {
            moveToSystem(app)
            return
        }
        val res = app.resources
        val locales = stored(app)?.let { LocaleList(it) } ?: systemLocales(app)
        LocaleList.setDefault(locales)
        if (res.configuration.locales != locales) {
            res.updateConfiguration(Configuration(res.configuration).apply { setLocales(locales) }, res.displayMetrics)
        }
    }

    /** Before Android 13: what an activity passes to applyOverrideConfiguration. Null when there's nothing to change. */
    fun override(context: Context): Configuration? {
        if (native) return null
        val locale = stored(context) ?: return null
        LocaleList.setDefault(LocaleList(locale))
        return Configuration().apply {
            // Everything else stays the phone's; on Android 7 a new Configuration sets this one.
            fontScale = 0f
            setLocales(LocaleList(locale))
        }
    }

    /** After an update to Android 13 or newer, the system takes over what was picked before. */
    private fun moveToSystem(context: Context) {
        if (Build.VERSION.SDK_INT < 33) return
        val old = stored(context) ?: return
        val manager = context.getSystemService(LocaleManager::class.java)
        if (manager.applicationLocales.isEmpty) manager.applicationLocales = LocaleList(old)
        prefs(context).edit().remove(KEY).apply()
    }

    private fun systemLocales(context: Context): LocaleList =
        if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).systemLocales
        else Resources.getSystem().configuration.locales

    private fun LocaleList.toList() = List(size()) { get(it) }

    private fun prefs(context: Context) = context.getSharedPreferences("language", Context.MODE_PRIVATE)
    private fun stored(context: Context): Locale? = prefs(context).getString(KEY, null)?.let(Locale::forLanguageTag)

    /** "English" on a British phone stays British English, so dates keep the order you're used to. */
    internal fun withRegion(language: Locale, system: List<Locale>): Locale =
        if (language.country.isNotEmpty()) language else system.firstOrNull { it.language == language.language } ?: language
}

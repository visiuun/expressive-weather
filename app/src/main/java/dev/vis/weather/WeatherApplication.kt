package dev.vis.weather

import android.app.Application
import android.content.res.Configuration
import dev.vis.weather.data.AppLanguage
import dev.vis.weather.data.Updater
import dev.vis.weather.data.UserAgent
import dev.vis.weather.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class WeatherApplication : Application() {
    private lateinit var language: Locale

    override fun onCreate() {
        super.onCreate()
        AppLanguage.apply(this)
        language = resources.configuration.locales[0]
        L.init(this)
        UserAgent.value = "ExpressiveWeather/${BuildConfig.VERSION_NAME} (+${Updater.REPO_URL})"
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLanguage.apply(this)
        val now = resources.configuration.locales[0]
        if (now == language) return
        language = now
        CoroutineScope(Dispatchers.Default).launch { runCatching { WidgetUpdater.updateAll(this@WeatherApplication) } }
    }
}

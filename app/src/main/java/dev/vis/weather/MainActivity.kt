package dev.vis.weather

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import dev.vis.weather.ui.WeatherApp
import dev.vis.weather.ui.WeatherViewModel
import dev.vis.weather.widget.WidgetLinks
import dev.vis.weather.widget.widgetReceivers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: WeatherViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        dev.vis.weather.data.AppLanguage.override(newBase)?.let(::applyOverrideConfiguration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleWidgetIntent(intent)
        setContent { WeatherApp(vm) }
        publishWidgetPreviews()
        dev.vis.weather.alerts.AlertScheduler.sync(this)
    }

    override fun onStop() {
        super.onStop()
        // Apply the chosen (or weather-matched) launcher icon once the user has left the app.
        runCatching { dev.vis.weather.data.AppIcons.sync(this) }
        runCatching { dev.vis.weather.data.AutoBackup.onLeave(applicationContext) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null) return
        dev.vis.weather.data.WeatherLink.parse(intent.dataString)?.let { vm.openLink(it); return }
        if (intent.hasExtra(dev.vis.weather.alerts.Notifier.EXTRA_OPEN) || intent.hasExtra(dev.vis.weather.alerts.Notifier.EXTRA_PLACE)) {
            vm.openFromNotification(
                intent.getStringExtra(dev.vis.weather.alerts.Notifier.EXTRA_OPEN),
                intent.getStringExtra(dev.vis.weather.alerts.Notifier.EXTRA_PLACE),
            )
            return
        }
        // App shortcuts (long-press the launcher icon)
        when (intent.action) {
            "dev.vis.weather.action.MAP", "dev.vis.weather.action.ALERTS", "dev.vis.weather.action.FRIENDS" -> {
                vm.openFromNotification(intent.action!!.substringAfterLast('.').lowercase(), null)
                return
            }
        }
        if (!intent.hasExtra(WidgetLinks.EXTRA_PLACE)) return
        vm.openFromWidget(
            intent.getStringExtra(WidgetLinks.EXTRA_PLACE),
            intent.getStringExtra(WidgetLinks.EXTRA_METRIC),
            intent.getIntExtra(WidgetLinks.EXTRA_DAY, -1),
        )
    }

    /** Android 15+ shows live-rendered previews in the widget picker; publish once per app version. */
    private fun publishWidgetPreviews() {
        if (Build.VERSION.SDK_INT < 35) return
        val sp = getSharedPreferences("weather", MODE_PRIVATE)
        val version = BuildConfig.VERSION_CODE.toLong()
        // Bump the key when widget designs change so the picker gets fresh previews.
        if (sp.getLong(PREVIEWS_KEY, 0) == version) return
        lifecycleScope.launch {
            val mgr = GlanceAppWidgetManager(this@MainActivity)
            val ok = widgetReceivers.all {
                runCatching { mgr.setWidgetPreviews(it) == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS }.getOrDefault(false)
            }
            if (ok) sp.edit().putLong(PREVIEWS_KEY, version).apply()
        }
    }
}

/** Shared-prefs key recording which app version published the widget picker previews (bumped when widget designs change). */
private const val PREVIEWS_KEY = "widget_previews_v3"

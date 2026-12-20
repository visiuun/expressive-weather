package dev.vis.weather.wear

import androidx.compose.ui.test.junit4.createComposeRule
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.Place
import dev.vis.weather.data.Settings
import dev.vis.weather.wear.ui.WeatherApp
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every state of the watch app on small and large round watches (and with the largest
 * font), saves the images under src/test/screenshots and fails if anything would be clipped.
 *
 * Run: ./gradlew :wear:testDebugUnitTest -Proborazzi.test.record=true
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class AppScreenshotTest(private val watch: Watch) {

    @get:Rule
    val rule = createComposeRule()

    @Before
    fun setUp() = watch.apply()

    private fun ready(place: Place, forecast: Forecast, settings: Settings = metric, failed: Boolean = false) =
        WeatherUiState.Ready(place, forecast, settings, failed = failed)

    private fun show(state: WeatherUiState) = rule.setContent {
        WeatherApp(state, onRefresh = {}, onAllowLocation = {}, onImperial = {}, nowSec = NOW)
    }

    // The list has 11 items: header, hero, condition, range, 5 stats, units, updated.
    private val lastIndex = 10

    @Test
    fun sunnyTop() {
        show(ready(GHENT, fakeForecast()))
        rule.captureRound(watch, "app_sunny_top")
    }

    @Test
    fun sunnyBottom() {
        show(ready(GHENT, fakeForecast()))
        rule.scrollToEnd(lastIndex)
        rule.captureRound(watch, "app_sunny_bottom")
    }

    @Test
    fun rainNightLongPlace() {
        show(ready(LONG_PLACE, fakeForecast(temp = 6.0, code = 63, isDay = false, high = 8.0, low = 4.0, rain = 100.0, uv = 0.0)))
        rule.captureRound(watch, "app_rain_night_long_place_top")
    }

    @Test
    fun freezingImperial() {
        show(ready(GHENT, fakeForecast(temp = -27.0, code = 73, high = -21.0, low = -31.0, wind = 61.0), imperial))
        rule.captureRound(watch, "app_snow_imperial_top")
    }

    @Test
    fun hotImperialBottomOffline() {
        show(ready(GHENT, fakeForecast(temp = 40.0, code = 95, high = 42.0, low = 29.0, uv = 11.0, rain = 80.0), imperial, failed = true))
        rule.scrollToEnd(lastIndex)
        rule.captureRound(watch, "app_storm_imperial_offline_bottom")
    }

    @Test
    fun needsPermission() {
        show(WeatherUiState.NeedsPermission)
        rule.captureRound(watch, "app_needs_location")
    }

    @Test
    fun noLocation() {
        show(WeatherUiState.NoLocation)
        rule.captureRound(watch, "app_no_location")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun watches() = Watch.entries.map { arrayOf<Any>(it) }
    }
}

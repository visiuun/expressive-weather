package dev.vis.weather.wear

import androidx.compose.ui.test.junit4.createComposeRule
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.Place
import dev.vis.weather.data.Settings
import dev.vis.weather.wear.ui.WeatherApp
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.flow.flowOf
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

    private fun show(state: WeatherUiState, radar: RadarSource = fakeRadar()) = rule.setContent {
        WeatherApp(state, onRefresh = {}, onAllowLocation = {}, onImperial = {}, nowSec = NOW, radar = radar)
    }

    // header, hero, condition, range, "Hourly" + one card, "Radar" + card + credit, "Daily" + 7 days, "Right now" + 5 stats, units, updated.
    private val dailyIndex get() = 9
    private val nowIndex get() = dailyIndex + 8
    private val lastIndex get() = nowIndex + 7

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
    fun sunnyHourly() {
        show(ready(GHENT, fakeForecast()))
        rule.scrollToEnd(5)
        rule.captureRound(watch, "app_sunny_hourly")
    }

    /** Swiped to the last hour: it must be fully visible inside the card. */
    @Test
    fun sunnyHourlyScrolled() {
        show(ready(GHENT, fakeForecast()))
        rule.scrollToEnd(5)
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange))
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(10_000f, 0f) }
        rule.captureRound(watch, "app_sunny_hourly_scrolled")
    }

    @Test
    fun sunnyDaily() {
        show(ready(GHENT, fakeForecast()))
        rule.scrollToEnd(dailyIndex + 2)
        rule.captureRound(watch, "app_sunny_daily")
    }

    @Test
    fun sunnyDetails() {
        show(ready(GHENT, fakeForecast()))
        rule.scrollToEnd(nowIndex + 2)
        rule.captureRound(watch, "app_sunny_details")
    }

    @Test
    fun rainStarts() {
        show(ready(GHENT, fakeForecast(rain = 90.0, minutes = listOf(0.0, 0.0, 0.0, 0.0, 0.2, 0.5, 1.4, 2.1, 0.9, 0.4, 0.0, 0.0))))
        rule.scrollToEnd(7)
        rule.captureRound(watch, "app_rain_starts")
    }

    @Test
    fun staysDry() {
        show(ready(GHENT, fakeForecast(minutes = List(12) { 0.0 })))
        rule.scrollToEnd(7)
        rule.captureRound(watch, "app_rain_dry")
    }

    @Test
    fun radar() {
        show(ready(GHENT, fakeForecast(), twelveHour))
        rule.scrollToEnd(7)
        rule.captureRound(watch, "app_radar")
    }

    @Test
    fun radarUnavailable() {
        show(ready(GHENT, fakeForecast()), { _, _ -> flowOf(Radar(null, emptyList())) })
        rule.scrollToEnd(7)
        rule.captureRound(watch, "app_radar_unavailable")
    }

    @Test
    fun snowImperialDaily() {
        show(ready(GHENT, fakeForecast(temp = -27.0, code = 73, high = -21.0, low = -31.0, wind = 61.0, rain = 90.0), imperial))
        rule.scrollToEnd(dailyIndex + 2)
        rule.captureRound(watch, "app_snow_imperial_daily")
    }

    @Test
    fun rainNightHourly() {
        show(ready(LONG_PLACE, fakeForecast(temp = 6.0, code = 63, isDay = false, high = 8.0, low = 4.0, rain = 100.0, uv = 0.0), twelveHour))
        rule.scrollToEnd(5)
        rule.captureRound(watch, "app_rain_night_hourly_12h")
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
        fun watches() = (Watch.entries - Watch.LARGE_LARGEST_FONT).map { arrayOf<Any>(it) }
    }
}

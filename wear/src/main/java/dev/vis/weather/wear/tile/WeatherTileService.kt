package dev.vis.weather.wear.tile

import android.content.ComponentName
import android.content.Context
import androidx.concurrent.futures.SuspendToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.weight
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ProtoLayoutScope
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.layout.androidImageResource
import androidx.wear.protolayout.layout.column
import androidx.wear.protolayout.layout.imageResource
import androidx.wear.protolayout.layout.row
import androidx.wear.protolayout.layout.spacer
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.PrimaryLayoutMargins
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.icon
import androidx.wear.protolayout.material3.materialScopeWithResources
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.LayoutModifier
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.modifiers.contentDescription
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import dev.vis.weather.core.R as CoreR
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.ui.Fmt
import dev.vis.weather.wear.RAIN_MATTERS
import dev.vis.weather.wear.Saved
import dev.vis.weather.wear.nextDays
import dev.vis.weather.wear.nextHours
import dev.vis.weather.wear.MainActivity
import dev.vis.weather.wear.R
import dev.vis.weather.wear.weatherArt
import java.time.format.TextStyle
import java.util.Locale

/**
 * The weather Tile: place, temperature with the weather icon, the condition, today's range, and
 * what it feels like, the chance of rain and the wind.
 *
 * Built with ProtoLayout Material 3's [primaryLayout], which sizes its title, main and bottom
 * slots and their margins for the watch's screen size and shape, so nothing reaches the
 * clipped corners of a round display. The screenshot tests check this on small and large watches.
 */
class WeatherTileService : WeatherTile(::tileLayout)

/** The next hours. */
class HourlyTileService : WeatherTile(::hourlyTileLayout)

/** The next days. */
class DailyTileService : WeatherTile(::dailyTileLayout)

/** The current weather and the next hours together. */
class NowHoursTileService : WeatherTile(::nowHoursTileLayout)

/** Draws the saved weather with [layout]. */
abstract class WeatherTile(
    private val layout: (Context, DeviceParameters, ProtoLayoutScope, TileData?) -> LayoutElement,
) : TileService() {

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> =
        SuspendToFutureAdapter.launchFuture {
            val data = loadTileData(this@WeatherTile)
            val root = layout(this@WeatherTile, requestParams.deviceConfiguration, requestParams.scope, data)
            TileBuilders.Tile.Builder()
                .setResourcesVersion(RESOURCES_VERSION)
                .setFreshnessIntervalMillis(FRESHNESS_MS)
                .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(root))
                .build()
        }

    companion object {
        private const val RESOURCES_VERSION = "1"
        private const val FRESHNESS_MS = 30 * 60_000L

        /** Redraw all weather Tiles. */
        fun requestUpdate(context: Context) {
            listOf(WeatherTileService::class.java, HourlyTileService::class.java, DailyTileService::class.java, NowHoursTileService::class.java)
                .forEach { runCatching { getUpdater(context).requestUpdate(it) } }
        }
    }
}

/** A chance of rain, and whether it's high enough to stand out. */
class TileRain(val text: String, val likely: Boolean) {
    companion object {
        fun of(fmt: Fmt, chance: Double) = TileRain(fmt.pct(chance), chance >= RAIN_MATTERS)
    }
}

/** One hour on the forecast Tile. */
class TileHour(val time: String, val temp: String, val icon: Int, val rain: TileRain)

/** One day on the forecast Tile. */
class TileDay(val name: String, val icon: Int, val high: String, val low: String)

/** Everything the Tiles show, already formatted. Null means the app hasn't found a place yet. */
class TileData(
    val place: String,
    val temp: String,
    val condition: String,
    val high: String,
    val low: String,
    val icon: Int,
    val feelsLike: String,
    val rain: TileRain,
    val wind: String,
    /** [wind] without its unit. */
    val windNumber: String,
    val hours: List<TileHour> = emptyList(),
    /** From tomorrow on. */
    val days: List<TileDay> = emptyList(),
)

/** Reads only the saved forecast: a Tile that waits for the network shows up black. */
suspend fun loadTileData(context: Context, nowSec: Long = System.currentTimeMillis() / 1000): TileData? {
    val saved = Saved.load(context, nowSec) ?: return null
    val fmt = saved.fmt
    val now = saved.now
    return TileData(
        place = saved.place.name,
        temp = fmt.temp(now.temp),
        condition = WeatherInfo.describe(now.code, now.isDay),
        high = "↑${fmt.temp(now.high)}",
        low = "↓${fmt.temp(now.low)}",
        icon = weatherArt(now.sky, now.isDay).mono,
        feelsLike = fmt.temp(now.feelsLike),
        rain = TileRain.of(fmt, now.precipChance),
        wind = fmt.wind(now.windKmh),
        windNumber = fmt.windNum(now.windKmh),
        hours = nextHours(saved.forecast, nowSec, 4).map { h ->
            TileHour(fmt.hour(h.time), fmt.temp(h.temp), weatherArt(WeatherInfo.sky(h.code), h.isDay).mono, TileRain.of(fmt, h.precipProb))
        },
        // Today is on the other Tiles.
        days = nextDays(saved.forecast, nowSec, 5).drop(1).map { d ->
            TileDay(
                d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()), weatherArt(WeatherInfo.sky(d.code), true).mono,
                fmt.temp(d.max), fmt.temp(d.min),
            )
        },
    )
}

fun tileLayout(context: Context, device: DeviceParameters, scope: ProtoLayoutScope, data: TileData?): LayoutElement =
    tileFrame(context, device, scope, data, WEATHER_MARGINS) { weatherContent(context, device, it) }

private val DeviceParameters.largeFont get() = fontScale > 1.1f

/** A small watch with a large font: only the essentials fit on a line. */
private val DeviceParameters.cramped get() = screenWidthDp < 225 && largeFont

/** Three on small watches and with a large font, otherwise four, so each column keeps enough width for "12 PM" and "100%". */
private val DeviceParameters.columns get() = if (screenWidthDp >= 225 && !largeFont) 4 else 3

/** The next hours in columns, each with its chance of rain. */
fun hourlyTileLayout(context: Context, device: DeviceParameters, scope: ProtoLayoutScope, data: TileData?): LayoutElement =
    tileFrame(context, device, scope, data, HOURLY_MARGINS) { d ->
        val columns = d.hours.take(device.columns).map { h ->
            column(
                text(h.time.layoutString, typography = Typography.LABEL_SMALL, color = colorScheme.onSurfaceVariant, maxLines = 1),
                spacer(height = dp(4f)),
                icon(imageResource(androidImageResource(h.icon)), width = dp(26f), height = dp(26f), tintColor = colorScheme.tertiary),
                spacer(height = dp(4f)),
                text(h.temp.layoutString, typography = Typography.TITLE_MEDIUM, color = colorScheme.onSurface, maxLines = 1),
                spacer(height = dp(2f)),
                rainChance(context, h.rain, showDrop = !device.cramped),
                horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER,
                width = weight(1f),
            )
        }
        row(*columns.toTypedArray(), width = expand(), verticalAlignment = LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
    }

/** The next days in columns, each with its highest and lowest temperature. */
fun dailyTileLayout(context: Context, device: DeviceParameters, scope: ProtoLayoutScope, data: TileData?): LayoutElement =
    tileFrame(context, device, scope, data, HOURLY_MARGINS) { d ->
        val columns = d.days.take(device.columns).map { day ->
            column(
                text(day.name.layoutString, typography = Typography.LABEL_SMALL, color = colorScheme.onSurfaceVariant, maxLines = 1),
                spacer(height = dp(4f)),
                icon(imageResource(androidImageResource(day.icon)), width = dp(26f), height = dp(26f), tintColor = colorScheme.tertiary),
                spacer(height = dp(4f)),
                text(day.high.layoutString, typography = Typography.TITLE_MEDIUM, color = colorScheme.onSurface, maxLines = 1),
                text(day.low.layoutString, typography = Typography.LABEL_MEDIUM, color = colorScheme.onSurfaceVariant, maxLines = 1),
                horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER,
                width = weight(1f),
            )
        }
        row(*columns.toTypedArray(), width = expand(), verticalAlignment = LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
    }

/** The current weather above the next hours. With little room, the hours go without their icons. */
fun nowHoursTileLayout(context: Context, device: DeviceParameters, scope: ProtoLayoutScope, data: TileData?): LayoutElement =
    tileFrame(context, device, scope, data, HOURLY_MARGINS) { d ->
        val columns = d.hours.take(device.columns).map { h ->
            column(
                *listOfNotNull(
                    text(h.time.layoutString, typography = Typography.LABEL_SMALL, color = colorScheme.onSurfaceVariant, maxLines = 1),
                    if (device.cramped) null
                    else icon(imageResource(androidImageResource(h.icon)), width = dp(18f), height = dp(18f), tintColor = colorScheme.tertiary),
                    text(h.temp.layoutString, typography = Typography.LABEL_MEDIUM, color = colorScheme.onSurface, maxLines = 1),
                ).toTypedArray(),
                horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER,
                width = weight(1f),
            )
        }
        column(
            currentRow(d),
            spacer(height = dp(4f)),
            row(*columns.toTypedArray(), width = expand(), verticalAlignment = LayoutElementBuilders.VERTICAL_ALIGN_CENTER),
            width = expand(),
            horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER,
        )
    }

/** A drop and the percentage, in the accent colour when rain is likely enough to matter. */
private fun MaterialScope.rainChance(context: Context, rain: TileRain, showDrop: Boolean): LayoutElement {
    val color = if (rain.likely) colorScheme.primary else colorScheme.onSurfaceVariant
    val percentage = text(rain.text.layoutString, typography = Typography.LABEL_SMALL, color = color, maxLines = 1)
    val drop = icon(imageResource(androidImageResource(R.drawable.ic_w_drop)), width = dp(10f), height = dp(10f), tintColor = color)
    return row(
        *if (showDrop) arrayOf(drop, spacer(width = dp(2f)), percentage) else arrayOf(percentage),
        verticalAlignment = LayoutElementBuilders.VERTICAL_ALIGN_CENTER,
        modifier = LayoutModifier.contentDescription("${context.getString(R.string.wr_rain_chance)} ${rain.text}"),
    )
}

/**
 * Without a bottom button, [primaryLayout] keeps a sixth of the screen free on the sides and below,
 * too much for the weather on a small watch. These still keep the last line inside the round edge;
 * the hours, with a wider last line, stay higher up.
 */
private val WEATHER_MARGINS = PrimaryLayoutMargins.customizedPrimaryLayoutMargin(0.06f, 0.06f, 0.115f)
private val HOURLY_MARGINS = PrimaryLayoutMargins.customizedPrimaryLayoutMargin(0.06f, 0.06f, 0.16f)

private fun tileFrame(
    context: Context,
    device: DeviceParameters,
    scope: ProtoLayoutScope,
    data: TileData?,
    margins: PrimaryLayoutMargins,
    content: MaterialScope.(TileData) -> LayoutElement,
): LayoutElement {
    val openApp = clickable(
        ActionBuilders.launchAction(ComponentName(context, MainActivity::class.java)),
        id = "open",
    )
    // The watch's own colours, like the Tiles around it; the standard ones on a watch without them (before Wear OS 6).
    return materialScopeWithResources(context, scope, device, allowDynamicTheme = true) {
        primaryLayout(
            titleSlot = data?.let { d -> { text(d.place.layoutString, maxLines = 1) } },
            mainSlot = { if (data == null) setupContent(context) else content(data) },
            // Tapping anywhere opens the app. The button is only there when there's no weather yet:
            // on a small watch it takes the room of two lines of weather.
            bottomSlot = if (data != null) null else {
                { textEdgeButton(onClick = openApp) { text(context.getString(R.string.wr_open).layoutString) } }
            },
            onClick = openApp,
            margins = if (data == null) PrimaryLayoutMargins.DEFAULT_PRIMARY_LAYOUT_MARGIN else margins,
        )
    }
}

/** The weather icon, the temperature and today's range. */
private fun MaterialScope.currentRow(d: TileData): LayoutElement =
    row(
        icon(imageResource(androidImageResource(d.icon)), width = dp(32f), height = dp(32f), tintColor = colorScheme.tertiary),
        spacer(width = dp(6f)),
        text(d.temp.layoutString, typography = Typography.NUMERAL_MEDIUM, color = colorScheme.onSurface),
        spacer(width = dp(6f)),
        column(
            text(d.high.layoutString, typography = Typography.LABEL_SMALL, color = colorScheme.onSurface, maxLines = 1),
            text(d.low.layoutString, typography = Typography.LABEL_SMALL, color = colorScheme.onSurfaceVariant, maxLines = 1),
            horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_START,
        ),
        verticalAlignment = LayoutElementBuilders.VERTICAL_ALIGN_CENTER,
    )

private fun MaterialScope.weatherContent(context: Context, device: DeviceParameters, d: TileData): LayoutElement =
    column(
        currentRow(d),
        text(d.condition.layoutString, typography = Typography.TITLE_SMALL, color = colorScheme.onSurface, maxLines = 1),
        spacer(height = dp(6f)),
        row(
            stat(R.drawable.ic_w_feels, d.feelsLike, context.getString(CoreR.string.m_metric_feels)),
            spacer(width = dp(10f)),
            stat(R.drawable.ic_w_drop, d.rain.text, context.getString(R.string.wr_rain_chance), highlight = d.rain.likely),
            spacer(width = dp(10f)),
            stat(
                R.drawable.ic_w_wind, if (device.cramped) d.windNumber else d.wind,
                context.getString(CoreR.string.m_metric_wind), spoken = d.wind,
            ),
        ),
        horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER,
    )

/** One detail below the current weather: an icon above its value. [label] is what a screen reader says. */
private fun MaterialScope.stat(icon: Int, value: String, label: String, highlight: Boolean = false, spoken: String = value): LayoutElement {
    val color = if (highlight) colorScheme.primary else colorScheme.onSurfaceVariant
    return column(
        icon(imageResource(androidImageResource(icon)), width = dp(16f), height = dp(16f), tintColor = color),
        spacer(height = dp(2f)),
        text(value.layoutString, typography = Typography.LABEL_SMALL, color = if (highlight) color else colorScheme.onSurface, maxLines = 1),
        horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER,
        modifier = LayoutModifier.contentDescription("$label $spoken"),
    )
}

private fun MaterialScope.setupContent(context: Context): LayoutElement =
    text(
        context.getString(R.string.wr_tile_setup).layoutString,
        typography = Typography.BODY_MEDIUM,
        color = colorScheme.onSurface,
        maxLines = 3,
    )

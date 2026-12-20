package dev.vis.weather.wear.tile

import android.content.ComponentName
import android.content.Context
import androidx.concurrent.futures.SuspendToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.DimensionBuilders.dp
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
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.icon
import androidx.wear.protolayout.material3.materialScopeWithResources
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import dev.vis.weather.data.ForecastRepo
import dev.vis.weather.data.Prefs
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.ui.Fmt
import dev.vis.weather.wear.Conditions
import dev.vis.weather.wear.MainActivity
import dev.vis.weather.wear.R
import dev.vis.weather.wear.ui.Look
import dev.vis.weather.wear.ui.Palette
import dev.vis.weather.wear.weatherArt

/**
 * The weather Tile: place, temperature with the weather icon, the condition and today's range.
 *
 * Built with ProtoLayout Material 3's [primaryLayout], which sizes its title, main and bottom
 * slots and their margins for the watch's screen size and shape, so nothing reaches the
 * clipped corners of a round display. The screenshot tests check this on small and large watches.
 */
class WeatherTileService : TileService() {

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> =
        SuspendToFutureAdapter.launchFuture {
            val data = loadTileData(this@WeatherTileService)
            val layout = tileLayout(this@WeatherTileService, requestParams.deviceConfiguration, requestParams.scope, data)
            TileBuilders.Tile.Builder()
                .setResourcesVersion(RESOURCES_VERSION)
                .setFreshnessIntervalMillis(FRESHNESS_MS)
                .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout))
                .build()
        }

    companion object {
        private const val RESOURCES_VERSION = "1"
        private const val FRESHNESS_MS = 30 * 60_000L

        fun requestUpdate(context: Context) {
            runCatching { getUpdater(context).requestUpdate(WeatherTileService::class.java) }
        }
    }
}

/** Everything the Tile shows, already formatted. Null place means the app hasn't found one yet. */
class TileData(
    val place: String,
    val temp: String,
    val condition: String,
    val highLow: String,
    val look: Look,
    val icon: Int,
)

suspend fun loadTileData(context: Context): TileData? {
    val prefs = Prefs(context)
    val place = prefs.currentPlace ?: return null
    val forecast = ForecastRepo.get(context, place, maxAgeMs = 30 * 60_000L) ?: return null
    val fmt = Fmt(prefs.settings.value, forecast.zone)
    val now = Conditions.of(forecast)
    return TileData(
        place = place.name,
        temp = fmt.temp(now.temp),
        condition = WeatherInfo.describe(now.code, now.isDay),
        highLow = context.getString(R.string.wr_high_low, fmt.temp(now.high), fmt.temp(now.low)),
        look = Look.of(now.sky, now.isDay),
        icon = weatherArt(now.sky, now.isDay).mono,
    )
}

private fun Palette.toTileColors() = ColorScheme(
    primary = primary.argb, primaryDim = primaryDim.argb, primaryContainer = primaryContainer.argb,
    onPrimary = onPrimary.argb, onPrimaryContainer = onPrimaryContainer.argb,
    secondary = secondary.argb, secondaryDim = secondaryDim.argb, secondaryContainer = secondaryContainer.argb,
    onSecondary = onSecondary.argb, onSecondaryContainer = onSecondaryContainer.argb,
    tertiary = tertiary.argb, tertiaryDim = tertiaryDim.argb, tertiaryContainer = tertiaryContainer.argb,
    onTertiary = onTertiary.argb, onTertiaryContainer = onTertiaryContainer.argb,
    surfaceContainerLow = surfaceContainerLow.argb, surfaceContainer = surfaceContainer.argb,
    surfaceContainerHigh = surfaceContainerHigh.argb,
    onSurface = onSurface.argb, onSurfaceVariant = onSurfaceVariant.argb,
    outline = outline.argb, outlineVariant = outlineVariant.argb,
)

fun tileLayout(context: Context, device: DeviceParameters, scope: ProtoLayoutScope, data: TileData?): LayoutElement {
    val openApp = clickable(
        ActionBuilders.launchAction(ComponentName(context, MainActivity::class.java)),
        id = "open",
    )
    val colors = (data?.look ?: Look.PARTLY_DAY).palette.toTileColors()
    return materialScopeWithResources(context, scope, device, allowDynamicTheme = false, defaultColorScheme = colors) {
        primaryLayout(
            titleSlot = data?.let { d -> { text(d.place.layoutString, maxLines = 1) } },
            mainSlot = { if (data == null) setupContent(context) else weatherContent(data) },
            bottomSlot = {
                textEdgeButton(onClick = openApp) { text(context.getString(R.string.wr_open).layoutString) }
            },
            onClick = openApp,
        )
    }
}

private fun MaterialScope.weatherContent(d: TileData): LayoutElement =
    column(
        row(
            text(d.temp.layoutString, typography = Typography.NUMERAL_MEDIUM, color = colorScheme.onSurface),
            spacer(width = dp(6f)),
            icon(
                imageResource(androidImageResource(d.icon)),
                width = dp(32f),
                height = dp(32f),
                tintColor = colorScheme.tertiary,
            ),
            verticalAlignment = LayoutElementBuilders.VERTICAL_ALIGN_CENTER,
        ),
        text(d.condition.layoutString, typography = Typography.TITLE_SMALL, color = colorScheme.onSurface, maxLines = 1),
        text(d.highLow.layoutString, typography = Typography.BODY_SMALL, color = colorScheme.onSurfaceVariant, maxLines = 1),
        horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER,
    )

private fun MaterialScope.setupContent(context: Context): LayoutElement =
    text(
        context.getString(R.string.wr_tile_setup).layoutString,
        typography = Typography.BODY_MEDIUM,
        color = colorScheme.onSurface,
        maxLines = 3,
    )

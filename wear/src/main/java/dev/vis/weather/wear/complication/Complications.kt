package dev.vis.weather.wear.complication

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.wear.MainActivity
import dev.vis.weather.wear.R
import dev.vis.weather.wear.Saved
import dev.vis.weather.wear.weatherArt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Complications {
    /** Ask watch faces to redraw both complications. */
    fun requestUpdate(context: Context) {
        for (cls in listOf(WeatherComplicationService::class.java, RainComplicationService::class.java)) {
            runCatching { ComplicationDataSourceUpdateRequester.create(context, ComponentName(context, cls)).requestUpdateAll() }
        }
    }
}

/** What a complication shows, already formatted, so the services and the tests share it. */
class ComplicationValues(
    val temp: String,
    val tempValue: Float,
    val low: Float,
    val high: Float,
    val condition: String,
    val place: String,
    val icon: Int,
    val rainChance: Float,
)

private fun text(s: String): ComplicationText = PlainComplicationText.Builder(s).build()

private fun icon(context: Context, res: Int) = MonochromaticImage.Builder(Icon.createWithResource(context, res)).build()

private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
    context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

/** The current temperature: "12°" with the weather glyph, or as a gauge between today's low and high. */
fun weatherComplication(context: Context, type: ComplicationType, v: ComplicationValues): ComplicationData? {
    val description = text("${v.temp} ${v.condition}")
    val image = icon(context, v.icon)
    return when (type) {
        ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(text(v.temp), description)
            .setMonochromaticImage(image).setTapAction(openApp(context)).build()
        ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(text("${v.temp} · ${v.condition}"), description)
            .setTitle(text(v.place)).setMonochromaticImage(image).setTapAction(openApp(context)).build()
        ComplicationType.RANGED_VALUE -> {
            // The gauge needs low ≤ value ≤ high, and the live reading can fall outside today's range.
            val lo = min(v.low, v.tempValue)
            val hi = max(v.high, v.tempValue).let { if (it <= lo) lo + 1 else it }
            RangedValueComplicationData.Builder(v.tempValue, lo, hi, description)
                .setText(text(v.temp)).setMonochromaticImage(image).setTapAction(openApp(context)).build()
        }
        ComplicationType.MONOCHROMATIC_IMAGE -> MonochromaticImageComplicationData.Builder(image, description)
            .setTapAction(openApp(context)).build()
        else -> null
    }
}

/** The highest chance of rain in the next 12 hours: "40%" with a drop, or as a 0–100 gauge. */
fun rainComplication(context: Context, type: ComplicationType, v: ComplicationValues): ComplicationData? {
    val pct = if (v.rainChance.isNaN()) "–" else "${v.rainChance.roundToInt()}%"
    val description = text("${context.getString(R.string.wr_rain_chance)} $pct")
    val image = icon(context, R.drawable.ic_w_drop)
    return when (type) {
        ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(text(pct), description)
            .setMonochromaticImage(image).setTapAction(openApp(context)).build()
        ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
            if (v.rainChance.isNaN()) 0f else v.rainChance, 0f, 100f, description,
        ).setText(text(pct)).setMonochromaticImage(image).setTapAction(openApp(context)).build()
        else -> null
    }
}

private suspend fun loadValues(context: Context): ComplicationValues? {
    val s = Saved.load(context) ?: return null
    val now = s.now
    return ComplicationValues(
        temp = s.fmt.temp(now.temp),
        tempValue = s.fmt.tempValue(now.temp).toFloat(),
        low = s.fmt.tempValue(now.low).toFloat(),
        high = s.fmt.tempValue(now.high).toFloat(),
        condition = WeatherInfo.describe(now.code, now.isDay),
        place = s.place.name,
        icon = weatherArt(now.sky, now.isDay).mono,
        rainChance = now.precipChance.toFloat(),
    )
}

/** Shown in the watch face editor's picker. */
fun previewValues(context: Context) = ComplicationValues(
    temp = "12°", tempValue = 12f, low = 3f, high = 14f,
    condition = WeatherInfo.describe(2, true), place = context.getString(R.string.wr_tile_label),
    icon = R.drawable.ic_glyph_partly, rainChance = 40f,
)

class WeatherComplicationService : SuspendingComplicationDataSourceService() {
    override fun getPreviewData(type: ComplicationType) = weatherComplication(this, type, previewValues(this))
    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? =
        loadValues(this)?.let { weatherComplication(this, request.complicationType, it) }
}

class RainComplicationService : SuspendingComplicationDataSourceService() {
    override fun getPreviewData(type: ComplicationType) = rainComplication(this, type, previewValues(this))
    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? =
        loadValues(this)?.let { rainComplication(this, request.complicationType, it) }
}

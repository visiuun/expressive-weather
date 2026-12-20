package dev.vis.weather.wear.ui

import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.hct.Hct
import com.materialkolor.palettes.TonalPalette
import com.materialkolor.scheme.SchemeExpressive
import dev.vis.weather.data.Sky
import kotlin.math.max

/**
 * The watch's colours follow the weather, like the phone app: one seed per sky, turned into a
 * dark Material 3 Expressive palette. Shared by the app (Compose) and the Tile (ProtoLayout).
 *
 * Seeds, accents and chroma pins are the phone app's [SkyKind] values.
 */
enum class Look(val seed: Long, val accent: Long, val primaryChroma: Double?) {
    CLEAR_DAY(0xFFF5A623, 0xFFFFC83D, null),
    CLEAR_NIGHT(0xFF2B4C8F, 0xFFE8C66A, null),
    PARTLY_DAY(0xFF5DA9E9, 0xFFF4B740, null),
    PARTLY_NIGHT(0xFF34558B, 0xFFD9BE72, null),
    CLOUDY_DAY(0xFF66788A, 0xFF5E9AA8, 14.0),
    CLOUDY_NIGHT(0xFF4B5868, 0xFF6F9FB8, 12.0),
    FOG_DAY(0xFF87A08F, 0xFFA3B18A, 16.0),
    FOG_NIGHT(0xFF5F7468, 0xFF8FA383, 14.0),
    DRIZZLE_DAY(0xFF4A9BAE, 0xFF7FB8C9, null),
    DRIZZLE_NIGHT(0xFF2F6F80, 0xFF6FA6C0, null),
    RAIN_DAY(0xFF2C7DA0, 0xFF45B0C2, null),
    RAIN_NIGHT(0xFF1F5C78, 0xFF4FA3B8, null),
    FREEZING_DAY(0xFF3FB8D0, 0xFF7FB2E5, null),
    FREEZING_NIGHT(0xFF2A8299, 0xFF79A9D8, null),
    SNOW_DAY(0xFF8DB3DA, 0xFF9CC9E8, null),
    SNOW_NIGHT(0xFF5E80AB, 0xFF8DB9DC, null),
    THUNDER_DAY(0xFF4A5059, 0xFFFFD60A, 8.0),
    THUNDER_NIGHT(0xFF3A3F47, 0xFFFFD60A, 6.0),
    ;

    val palette: Palette by lazy { Palette.build(this) }

    companion object {
        fun of(sky: Sky, isDay: Boolean): Look = when (sky) {
            Sky.CLEAR -> if (isDay) CLEAR_DAY else CLEAR_NIGHT
            Sky.PARTLY -> if (isDay) PARTLY_DAY else PARTLY_NIGHT
            Sky.CLOUDY -> if (isDay) CLOUDY_DAY else CLOUDY_NIGHT
            Sky.FOG -> if (isDay) FOG_DAY else FOG_NIGHT
            Sky.DRIZZLE -> if (isDay) DRIZZLE_DAY else DRIZZLE_NIGHT
            Sky.RAIN -> if (isDay) RAIN_DAY else RAIN_NIGHT
            Sky.FREEZING -> if (isDay) FREEZING_DAY else FREEZING_NIGHT
            Sky.SNOW -> if (isDay) SNOW_DAY else SNOW_NIGHT
            Sky.THUNDER -> if (isDay) THUNDER_DAY else THUNDER_NIGHT
        }
    }
}

/** ARGB colours of a dark watch scheme. The background stays pure black for OLED screens. */
class Palette(
    val primary: Int, val primaryDim: Int, val primaryContainer: Int, val onPrimary: Int, val onPrimaryContainer: Int,
    val secondary: Int, val secondaryDim: Int, val secondaryContainer: Int, val onSecondary: Int, val onSecondaryContainer: Int,
    val tertiary: Int, val tertiaryDim: Int, val tertiaryContainer: Int, val onTertiary: Int, val onTertiaryContainer: Int,
    val surfaceContainerLow: Int, val surfaceContainer: Int, val surfaceContainerHigh: Int,
    val onSurface: Int, val onSurfaceVariant: Int, val outline: Int, val outlineVariant: Int,
) {
    companion object {
        fun build(look: Look): Palette {
            val hct = Hct.fromInt(look.seed.toInt())
            val base = SchemeExpressive(hct, true, 0.0, ColorSpec.SpecVersion.SPEC_2025)
            val p = look.primaryChroma?.let { TonalPalette.fromHueAndChroma(base.primaryPalette.hue, it) } ?: base.primaryPalette
            val s = base.secondaryPalette
            val a = Hct.fromInt(look.accent.toInt())
            val t = TonalPalette.fromHueAndChroma(a.hue, max(a.chroma, 36.0))
            val n = base.neutralPalette
            val nv = base.neutralVariantPalette
            return Palette(
                p.tone(80), p.tone(65), p.tone(30), p.tone(20), p.tone(90),
                s.tone(80), s.tone(65), s.tone(30), s.tone(20), s.tone(90),
                t.tone(85), t.tone(70), t.tone(30), t.tone(20), t.tone(90),
                n.tone(8), n.tone(14), n.tone(20),
                n.tone(94), nv.tone(80), nv.tone(60), nv.tone(30),
            )
        }
    }
}

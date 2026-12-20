package dev.vis.weather.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography
import dev.vis.weather.wear.R

/**
 * Google Sans Flex in the phone app's default "Chunky" style: wide (wdth 125, 118 for the big
 * numbers), one weight step heavier and fully rounded.
 */
@OptIn(ExperimentalTextApi::class)
private fun flex(wdth: Float, shift: Int): FontFamily = FontFamily(
    listOf(300, 400, 500, 600, 700, 800).map { w ->
        Font(
            R.font.google_sans_flex,
            FontWeight(w),
            variationSettings = FontVariation.Settings(
                FontVariation.Setting("wght", (w + shift).coerceIn(1, 1000).toFloat()),
                FontVariation.Setting("wdth", wdth),
                FontVariation.Setting("ROND", 100f),
            ),
        )
    },
)

val ChunkyFont: FontFamily = flex(125f, 100)
val ChunkyDisplayFont: FontFamily = flex(118f, 100)

fun Palette.toColorScheme(): ColorScheme = ColorScheme(
    primary = Color(primary), primaryDim = Color(primaryDim), primaryContainer = Color(primaryContainer),
    onPrimary = Color(onPrimary), onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary), secondaryDim = Color(secondaryDim), secondaryContainer = Color(secondaryContainer),
    onSecondary = Color(onSecondary), onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary), tertiaryDim = Color(tertiaryDim), tertiaryContainer = Color(tertiaryContainer),
    onTertiary = Color(onTertiary), onTertiaryContainer = Color(onTertiaryContainer),
    surfaceContainerLow = Color(surfaceContainerLow), surfaceContainer = Color(surfaceContainer),
    surfaceContainerHigh = Color(surfaceContainerHigh),
    onSurface = Color(onSurface), onSurfaceVariant = Color(onSurfaceVariant),
    outline = Color(outline), outlineVariant = Color(outlineVariant),
    background = Color.Black, onBackground = Color(onSurface),
)

@Composable
fun WeatherWearTheme(look: Look, content: @Composable () -> Unit) {
    val colors = remember(look) { look.palette.toColorScheme() }
    val typography = remember {
        val base = Typography(defaultFontFamily = ChunkyFont)
        base.copy(
            numeralExtraLarge = base.numeralExtraLarge.copy(fontFamily = ChunkyDisplayFont),
            numeralLarge = base.numeralLarge.copy(fontFamily = ChunkyDisplayFont),
            displayLarge = base.displayLarge.copy(fontFamily = ChunkyDisplayFont),
        )
    }
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

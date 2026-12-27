package dev.vis.weather.wear

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import dev.vis.weather.data.Settings
import org.junit.Assert.assertEquals
import org.robolectric.RuntimeEnvironment
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** The watches every screen is checked on. */
enum class Watch(val qualifiers: String, val fontScale: Float) {
    /** 192 dp, e.g. Pixel Watch 41 mm, Galaxy Watch 40 mm. */
    SMALL(RobolectricDeviceQualifiers.WearOSSmallRound, 1f),

    /** 227 dp, e.g. Pixel Watch 45 mm, Galaxy Watch 44 mm. */
    LARGE(RobolectricDeviceQualifiers.WearOSLargeRound, 1f),

    /** The small watch with the largest system font size, the case most likely to clip. */
    SMALL_LARGEST_FONT(RobolectricDeviceQualifiers.WearOSSmallRound, 1.24f),

    /** The large watch with the largest system font size: more columns than the small one, so less room for each. */
    LARGE_LARGEST_FONT(RobolectricDeviceQualifiers.WearOSLargeRound, 1.24f),
    ;

    fun apply() {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
    }
}

/**
 * Fails when something that should be fully visible is drawn outside the circle of a round watch:
 * on the watch that part would be cut off. One pixel of slack is allowed for anti-aliasing.
 *
 * [regions] limits the check to those rectangles (left, top, right, bottom in pixels); null checks
 * the whole image. Scrolling lists pass the items that are fully on screen: an item that is only
 * half scrolled in at the top or bottom edge is meant to be partly hidden.
 */
fun assertInsideRoundScreen(bitmap: Bitmap, name: String, regions: List<IntArray>? = null) {
    val w = bitmap.width
    val h = bitmap.height
    val cx = w / 2f
    val cy = h / 2f
    val r = min(w, h) / 2f + 1f
    var outside = 0
    val where = mutableSetOf<String>()
    for (y in 0 until h) for (x in 0 until w) {
        val dx = x + 0.5f - cx
        val dy = y + 0.5f - cy
        if (dx * dx + dy * dy <= r * r) continue
        if (regions != null && regions.none { x >= it[0] && y >= it[1] && x < it[2] && y < it[3] }) continue
        val c = bitmap.getPixel(x, y)
        if (Color.alpha(c) > 40 && max(Color.red(c), max(Color.green(c), Color.blue(c))) > 40) {
            outside++
            regions?.firstOrNull { x >= it[0] && y >= it[1] && x < it[2] && y < it[3] }?.let { where += it.joinToString(",") }
        }
    }
    assertEquals("$name draws $outside pixels outside the round screen (in $where)", 0, outside)
}

private const val EDGE_ZONE = 0.15f

private fun SemanticsNode.isInScrollingList(): Boolean {
    var p = parent
    while (p != null) {
        if (SemanticsActions.ScrollBy in p.config) return true
        p = p.parent
    }
    return false
}

fun screenshotPath(watch: Watch, name: String) = "src/test/screenshots/${watch.name.lowercase()}/$name.png"

val metric = Settings()
val imperial = WatchSettings.withUnits(Settings(), imperial = true)
/** Metric with a 12-hour clock: "11 PM" is the widest hour label. */
val twelveHour = Settings().copy(use24h = false)

/** Capture the whole screen, check it for clipping and save it. */
fun androidx.compose.ui.test.junit4.ComposeContentTestRule.captureRound(watch: Watch, name: String) {
    waitForIdle()
    // Saved first, so a failing check still leaves the image to look at.
    onRoot().captureRoboImage(screenshotPath(watch, name))
    val bitmap = onRoot().captureToImage().asAndroidBitmap()
    val w = bitmap.width
    val h = bitmap.height
    val nodes = onAllNodes(SemanticsMatcher("any node") { true }, useUnmergedTree = true).fetchSemanticsNodes()
    val regions = nodes
        .filter { node ->
            val b = node.boundsInRoot
            val screenSized = b.width >= w * 0.95f && b.height >= h * 0.95f
            // Inside the scrolling list, the top and bottom 15% are where Wear lists shrink and
            // fade items that are scrolling in or out; an item there is meant to be partly hidden.
            val edge = if (node.isInScrollingList()) h * EDGE_ZONE else 0f
            !screenSized && b.top >= edge && b.bottom <= h - edge
        }
        .map { val b = it.boundsInRoot; intArrayOf(b.left.toInt(), b.top.toInt(), ceil(b.right).toInt(), ceil(b.bottom).toInt()) }
    assertInsideRoundScreen(bitmap, "${watch.name}/$name", regions)
}

fun androidx.compose.ui.test.junit4.ComposeContentTestRule.scrollToEnd(lastIndex: Int) {
    onNode(hasScrollToIndexAction()).performScrollToIndex(lastIndex)
    waitForIdle()
}

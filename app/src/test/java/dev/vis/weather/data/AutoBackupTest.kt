package dev.vis.weather.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AutoBackupTest {
    private fun auto(day: Int) = "expressive-weather-auto-2027-01-%02d-080000.json".format(day)

    @Test fun `deletes the oldest ones over the limit`() {
        assertEquals(listOf(auto(1), auto(2)), AutoBackup.surplus(listOf(auto(3), auto(1), auto(5), auto(2), auto(4)), 3))
    }

    @Test fun `keeps everything under the limit`() {
        assertEquals(emptyList<String>(), AutoBackup.surplus(listOf(auto(1), auto(2)), 3))
    }

    @Test fun `never touches files it didn't make`() {
        val others = listOf("expressive-weather-backup-2020-01-01.json", "expressive-weather-auto-notes.json", "photo.jpg", auto(1) + ".bak")
        assertEquals(listOf(auto(1)), AutoBackup.surplus(others + listOf(auto(1), auto(2), auto(3), auto(4)), 3))
    }
}

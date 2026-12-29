package dev.vis.weather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoordinatesTest {
    private fun check(text: String, lat: Double, lon: Double) {
        val p = Coordinates.parse(text) ?: error("'$text' isn't read as a position")
        assertEquals(text, lat, p.first, 0.0001)
        assertEquals(text, lon, p.second, 0.0001)
    }

    @Test fun decimals() { // issue #31
        check("23.1234, 87.5678", 23.1234, 87.5678)
        check(" 23.1234,87.5678 ", 23.1234, 87.5678)
        check("23.1234 87.5678", 23.1234, 87.5678)
        check("(-33.86, -70.5)", -33.86, -70.5)
        check("−33.86, 151", -33.86, 151.0)
        check("23, 87", 23.0, 87.0)
        check("geo:51.05,3.72", 51.05, 3.72)
    }

    @Test fun decimalCommas() {
        check("23,1234 87,5678", 23.1234, 87.5678)
        check("23,1234; 87,5678", 23.1234, 87.5678)
        check("23,1234, 87,5678", 23.1234, 87.5678)
    }

    @Test fun hemispheres() {
        check("33.86° S, 70.5° W", -33.86, -70.5)
        check("70.5w 33.86s", -33.86, -70.5)
        check("23°07'24.2\"N 87°34'04.1\"E", 23.12339, 87.56781)
        check("51° 3′ N, 3° 43′ W", 51.05, -3.71667)
    }

    @Test fun namesAndImpossiblePositionsAreNotCoordinates() {
        listOf(
            "", "Ghent", "9000 Gent", "9000", "12 34", "23.1234", "23.1234,", "91, 10", "10, 181", "87.5N 23.1N",
            "-23.5 S, 10 E", "23°70'00\"N 87°34'04\"E", "1.2, 3.4, 5.6", "Area 51, 7",
        ).forEach { assertNull("'$it'", Coordinates.parse(it)) }
    }
}

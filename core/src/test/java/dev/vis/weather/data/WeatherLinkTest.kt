package dev.vis.weather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherLinkTest {
    private fun parse(query: String) = WeatherLink.parse("expressiveweather://open$query")

    @Test
    fun placeAndDay() {
        assertEquals(WeatherLink(Place("Ghent", "", 51.05, 3.72), 2), parse("?lat=51.05&lon=3.72&name=Ghent&day=2"))
        assertEquals(WeatherLink(Place("", "", -33.87, 151.21), null), parse("?lat=-33.87&lon=151.21"))
    }

    @Test
    fun namesAreDecoded() {
        assertEquals("São Paulo & more", parse("?lat=1&lon=2&name=S%C3%A3o%20Paulo+%26+more")?.place?.name)
        assertEquals("", parse("?lat=1&lon=2&name=%ZZ")?.place?.name)
        assertEquals("AB", parse("?lat=1&lon=2&name=A%0AB")?.place?.name)
        assertEquals(80, parse("?lat=1&lon=2&name=" + "x".repeat(500))?.place?.name?.length)
    }

    @Test
    fun withoutPlaceItKeepsTheChosenOne() {
        assertEquals(WeatherLink(null, 1), parse("?day=1"))
        assertEquals(WeatherLink(null, null), parse(""))
        assertEquals(WeatherLink(null, null), parse("/?day=-3"))
        assertEquals(WeatherLink(null, null), parse("?day=tomorrow"))
    }

    @Test
    fun positionsThatDontExistAreRefused() {
        assertNull(parse("?lat=91&lon=3"))
        assertNull(parse("?lat=51&lon=181"))
        assertNull(parse("?lat=NaN&lon=3"))
        assertNull(parse("?lat=51,05&lon=3"))
        assertNull(parse("?lat=51.05&day=1"))
    }

    @Test
    fun otherLinksAreIgnored() {
        assertNull(WeatherLink.parse(null))
        assertNull(WeatherLink.parse("weather://open/current//2"))
        assertNull(WeatherLink.parse("https://example.com/?lat=1&lon=2"))
    }
}

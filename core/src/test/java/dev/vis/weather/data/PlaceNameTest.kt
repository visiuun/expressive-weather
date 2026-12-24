package dev.vis.weather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Addresses as Nominatim gives them at zoom 14. */
class PlaceNameTest {
    @Test fun aVillageGoesBeforeItsDistrict() { // issue #14
        val a = mapOf("village" to "Dholmari", "county" to "Deshopran", "state_district" to "Purba Medinipur", "state" to "West Bengal")
        assertNull(WeatherApi.townName(a))
        assertEquals("Dholmari", WeatherApi.ruralName(a))
    }

    @Test fun aCityGoesBeforeItsSuburbs() {
        assertEquals("Berlin", WeatherApi.townName(mapOf("suburb" to "Kreuzberg", "borough" to "Friedrichshain-Kreuzberg", "city" to "Berlin")))
    }

    @Test fun theDistrictIsTheLastResort() {
        assertEquals("Barton County", WeatherApi.ruralName(mapOf("county" to "Barton County", "state" to "Kansas")))
    }
}

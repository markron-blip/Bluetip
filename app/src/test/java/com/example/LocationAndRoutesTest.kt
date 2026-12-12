package com.example

import com.example.location.LocationHelper
import com.example.location.RoutesApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationAndRoutesTest {

    @Test
    fun decodeEncodedPolyline_decodesStandardGooglePolyline() {
        // Standard Google Polyline reference example: "_p~iF~ps|U_ulLnnqC_mqNvxq`@"
        val points = RoutesApiClient.decodeEncodedPolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, points.size)
        assertEquals(38.5, points[0].first, 0.001)
        assertEquals(-120.2, points[0].second, 0.001)
        assertEquals(40.7, points[1].first, 0.001)
        assertEquals(-120.95, points[1].second, 0.001)
        assertEquals(43.252, points[2].first, 0.001)
        assertEquals(-126.453, points[2].second, 0.001)
    }

    @Test
    fun roundApproximate_roundsToNeighborhoodPrecision() {
        val (lat, lng) = LocationHelper.roundApproximate(37.774929, -122.419416)
        assertEquals(37.77, lat, 0.0001)
        assertEquals(-122.42, lng, 0.0001)
    }

    @Test
    fun formatDurationAndDistance_produceReadableLabels() {
        assertEquals("450 m", LocationHelper.formatDistance(450))
        assertEquals("2.4 km", LocationHelper.formatDistance(2420))
        assertEquals("14 min", LocationHelper.formatDurationSeconds(840))
        assertEquals("1h 15m", LocationHelper.formatDurationSeconds(4500))
        assertTrue(LocationHelper.formatDurationSeconds(15).endsWith("min"))
    }

    @Test
    fun mapsKeyFormatValidation_rejectsPlaceholderAndNumericValues() {
        assertEquals(false, RoutesApiClient.isMapsKeyFormatValid(null))
        assertEquals(false, RoutesApiClient.isMapsKeyFormatValid(""))
        assertEquals(false, RoutesApiClient.isMapsKeyFormatValid("MY_MAPS_API_KEY"))
        assertEquals(false, RoutesApiClient.isMapsKeyFormatValid("1090.00"))
        assertEquals(false, RoutesApiClient.isMapsKeyFormatValid("AQ.Ab8DummyNonMapsKeyExample12345678901234567890"))
        assertEquals(true, RoutesApiClient.isMapsKeyFormatValid("AIzaSyDummyGoogleMapsKeyExample12345"))
    }
}

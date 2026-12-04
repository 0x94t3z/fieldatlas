package xyz.fieldatlas.ui.research

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceListOriginTest {
    @Test fun aPlaceListNamesWhereItsPlacesComeFrom() {
        assertEquals("OpenStreetMap", placeListOrigin(listOf("osm-place-n1", "osm-place-w2")))
        assertEquals("Wikivoyage", placeListOrigin(listOf("wv-place-14066-0020", "wv-place-14066-0022")))
        assertEquals("OpenStreetMap and Wikivoyage", placeListOrigin(listOf("osm-place-n1", "wv-place-14066-0022")))
    }
}

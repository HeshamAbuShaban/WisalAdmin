package ps.wisal.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.geojson.Point
import ps.wisal.admin.core.ModerationState
import ps.wisal.admin.core.PendingPlace
import ps.wisal.admin.ui.map.AdminMapData

class AdminMapDataTest {
    private fun place(id: String, lat: Double? = 31.515, lng: Double? = 34.448) = PendingPlace(
        id = id,
        name = "مكان $id",
        categoryRaw = "library",
        categoryLabel = "مكتبة",
        area = "الرمال",
        landmark = null,
        addressDetails = null,
        description = null,
        services = emptyList(),
        latitude = lat,
        longitude = lng,
        contactPhone = null,
        contactWebsite = null,
        suggestedBy = null,
        createdAt = null,
        moderation = ModerationState.PENDING,
        photoCount = 0,
        extraNote = null,
    )

    @Test
    fun featuresKeepOnlyPlacesWithCoordinates() {
        val collection = AdminMapData.featureCollection(
            places = listOf(
                place("with-coords"),
                place("no-lat", lat = null),
                place("no-lng", lng = null),
            ),
            overlappingIds = emptySet(),
            okHex = "#0E7C7B",
            duplicateHex = "#B5622C",
        )

        val features = collection.features().orEmpty()
        assertEquals(1, features.size)
        assertEquals("with-coords", AdminMapData.placeIdFromFeature(features.first()))
    }

    @Test
    fun featureCarriesIdTintAndLngLatPoint() {
        val collection = AdminMapData.featureCollection(
            places = listOf(place("dup"), place("ok")),
            overlappingIds = setOf("dup"),
            okHex = "#0E7C7B",
            duplicateHex = "#B5622C",
        )
        val features = collection.features().orEmpty()
        val dup = features.first { AdminMapData.placeIdFromFeature(it) == "dup" }
        val ok = features.first { AdminMapData.placeIdFromFeature(it) == "ok" }

        assertEquals("#B5622C", dup.getStringProperty(AdminMapData.PROPERTY_TINT))
        assertEquals("#0E7C7B", ok.getStringProperty(AdminMapData.PROPERTY_TINT))
        val point = ok.geometry() as Point
        assertEquals(34.448, point.longitude(), 1e-6)
        assertEquals(31.515, point.latitude(), 1e-6)
    }

    @Test
    fun styleSwitchesWithDarkThemeAndUsesKeylessOpenFreeMap() {
        assertEquals(AdminMapData.STYLE_LIGHT_URL, AdminMapData.styleUrl(dark = false))
        assertEquals(AdminMapData.STYLE_DARK_URL, AdminMapData.styleUrl(dark = true))
        assertTrue(AdminMapData.STYLE_LIGHT_URL.startsWith("https://tiles.openfreemap.org/"))
        assertTrue(AdminMapData.STYLE_DARK_URL.startsWith("https://tiles.openfreemap.org/"))
        assertTrue(AdminMapData.ATTRIBUTION_TEXT.contains("OpenStreetMap"))
        assertTrue(AdminMapData.ATTRIBUTION_TEXT.contains("OpenMapTiles"))
        assertTrue(AdminMapData.ATTRIBUTION_TEXT.contains("OpenFreeMap"))
        assertEquals("https://www.openstreetmap.org/copyright", AdminMapData.ATTRIBUTION_URL)
    }

    @Test
    fun maplibreLogoWatermarkIsHiddenInFavourOfAttributionChip() {
        assertEquals(false, AdminMapData.SHOW_MAPLIBRE_LOGO)
    }

    @Test
    fun missingFeatureHasNoPlaceId() {
        assertNull(AdminMapData.placeIdFromFeature(null))
    }
}

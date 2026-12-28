package ps.wisal.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.admin.core.GeoRules
import ps.wisal.admin.core.ModerationState
import ps.wisal.admin.core.PendingPlace

class GeoRulesTest {
    private fun place(id: String, name: String, lat: Double?, lng: Double?): PendingPlace =
        PendingPlace(
            id = id,
            name = name,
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
    fun gazaBoundsContainTheStripAndClampToTheEdge() {
        assertTrue(GeoRules.isInsideGaza(31.515, 34.448))
        assertFalse(GeoRules.isInsideGaza(32.08, 34.78))
        assertFalse(GeoRules.isInsideGaza(31.0, 34.0))
        assertEquals(
            GeoRules.GAZA_NORTH to GeoRules.GAZA_WEST,
            GeoRules.clampToGaza(32.2, 33.9),
        )
        assertEquals(31.5 to 34.45, GeoRules.clampToGaza(31.5, 34.45))
    }

    @Test
    fun coordinatesKeepTheirOrderInArabicText() {
        assertEquals(
            "\u206631.5125، 34.4512\u2069",
            GeoRules.formatCoordinates(31.5125, 34.4512),
        )
    }

    @Test
    fun distanceIsMetersForACloseOffset() {
        val d = GeoRules.distanceMeters(31.5000, 34.4500, 31.5009, 34.4500)
        assertTrue("distance was $d", d in 95.0..105.0)
        assertEquals(0.0, GeoRules.distanceMeters(31.5, 34.45, 31.5, 34.45), 0.001)
        assertEquals(Double.MAX_VALUE, GeoRules.distanceMeters(31.5, 34.45, Double.NaN, 34.45), 0.0)
    }

    @Test
    fun pendingNearFindsPlacesWithinDuplicateRadius() {
        val target = place("a", "مكتبة النور", 31.5000, 34.4500)
        val close = place("b", "مقهى قريب", 31.5004, 34.4500) // about 44 m
        val far = place("c", "مكان بعيد", 31.5100, 34.4500) // about 1.1 km
        val noCoords = place("d", "بلا إحداثيات", null, null)

        val near = GeoRules.pendingNear(target, listOf(target, close, far, noCoords))
        assertEquals(listOf("b"), near.map { it.place.id })
        assertTrue(near.first().distanceMeters in 35.0..55.0)
        assertTrue(GeoRules.pendingNear(target, listOf(target, far)).isEmpty())
    }

    @Test
    fun overlapsMarksBothPlacesOfADuplicatePair() {
        val a = place("a", "مكتبة أ", 31.5000, 34.4500)
        val b = place("b", "مكتبة ب", 31.5005, 34.4500)
        val c = place("c", "بعيد", 31.5600, 34.5000)

        val map = GeoRules.overlaps(listOf(a, b, c))
        assertEquals(setOf("a", "b"), map.keys)
        assertEquals("b", map.getValue("a").first().place.id)
        assertEquals("a", map.getValue("b").first().place.id)
        assertFalse(map.containsKey("c"))
    }

    @Test
    fun publishedNearReadsAPublicSearchAndSkipsSelf() {
        val target = place("a", "مكتبة النور", 31.5000, 34.4500)
        val published = listOf(
            place("a", "نفس المكان", 31.5000, 34.4500),
            place("p1", "منشور قريب", 31.5008, 34.4500), // about 89 m
            place("p2", "منشور بعيد", 31.5200, 34.4500), // about 2.2 km
            place("p3", "بلا إحداثيات", null, null),
        )
        val near = GeoRules.publishedNear(target, published)
        assertEquals(listOf("p1"), near.map { it.place.id })
        assertTrue(GeoRules.publishedNear(target, listOf(published[0])).isEmpty())
    }

    @Test
    fun editorialNumbersReadWell() {
        assertEquals("أقل من متر", GeoRules.distanceText(0.4))
        assertEquals("45 م", GeoRules.distanceText(44.6))
        assertEquals("1.2 كم", GeoRules.distanceText(1210.0))
        assertEquals("يبعد 45 م عن «مكتبة النور»", GeoRules.nearbyLine("مكتبة النور", 44.6))
    }

    @Test
    fun offsetIsEastAndNorthInMeters() {
        val north = GeoRules.offsetMeters(31.5000, 34.4500, 31.5009, 34.4500)
        assertTrue("north was ${north.northMeters}", north.northMeters in 95.0..105.0)
        assertEquals(0.0, north.eastMeters, 0.5)
        val east = GeoRules.offsetMeters(31.5000, 34.4500, 31.5000, 34.4510)
        assertTrue("east was ${east.eastMeters}", east.eastMeters in 90.0..100.0)
        assertEquals(0.0, east.northMeters, 0.5)
    }
}

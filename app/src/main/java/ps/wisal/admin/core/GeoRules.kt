package ps.wisal.admin.core

import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A pending place close to the place under review. */
data class NearbyPending(
    val place: PendingPlace,
    val distanceMeters: Double,
)

/** A published place close to the place under review. */
data class NearbyPublished(
    val place: PendingPlace,
    val distanceMeters: Double,
)

/** Meters east and north of a reference point. */
data class RelativeOffset(
    val eastMeters: Double,
    val northMeters: Double,
)

/**
 * Pure geometry for review: the same 100 m duplicate radius the server uses
 * for pending suggestions, plus a small check against published places.
 */
object GeoRules {
    const val DUPLICATE_RADIUS_METERS = 100.0
    const val PUBLISHED_RADIUS_METERS = 150.0

    // Gaza Strip bounds and the small margin the map may drift before it eases back.
    const val GAZA_NORTH = 31.63
    const val GAZA_EAST = 34.62
    const val GAZA_SOUTH = 31.18
    const val GAZA_WEST = 34.16
    const val GAZA_CENTER_LAT = 31.41
    const val GAZA_CENTER_LNG = 34.37
    const val PAN_MARGIN_DEGREES = 0.10

    fun isInsideGaza(latitude: Double, longitude: Double): Boolean =
        latitude.isFinite() && longitude.isFinite() &&
            latitude in GAZA_SOUTH..GAZA_NORTH &&
            longitude in GAZA_WEST..GAZA_EAST

    /** Clamps a point to the strip; returns latitude to longitude. */
    fun clampToGaza(latitude: Double, longitude: Double): Pair<Double, Double> =
        latitude.coerceIn(GAZA_SOUTH, GAZA_NORTH) to longitude.coerceIn(GAZA_WEST, GAZA_EAST)

    /** Latitude then longitude, isolated so the order stays LTR inside Arabic text. */
    fun formatCoordinates(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "\u2066%.4f، %.4f\u2069", latitude, longitude)

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        if (!lat1.isFinite() || !lng1.isFinite() || !lat2.isFinite() || !lng2.isFinite()) return Double.MAX_VALUE
        val p1 = Math.toRadians(lat1)
        val p2 = Math.toRadians(lat2)
        val dLat = p2 - p1
        val dLng = Math.toRadians(lng2 - lng1)
        val h = sin(dLat / 2).pow(2) + cos(p1) * cos(p2) * sin(dLng / 2).pow(2)
        return 2 * 6_371_000.0 * asin(min(1.0, sqrt(h)))
    }

    /** East/north offset in meters from one point to another. */
    fun offsetMeters(centerLat: Double, centerLng: Double, lat: Double, lng: Double): RelativeOffset {
        val north = (lat - centerLat) * 111_320.0
        val east = (lng - centerLng) * 111_320.0 * cos(Math.toRadians(centerLat))
        return RelativeOffset(eastMeters = east, northMeters = north)
    }

    /** Pending places within [radiusMeters] of [place], nearest first. */
    fun pendingNear(
        place: PendingPlace,
        all: List<PendingPlace>,
        radiusMeters: Double = DUPLICATE_RADIUS_METERS,
    ): List<NearbyPending> {
        val lat = place.latitude ?: return emptyList()
        val lng = place.longitude ?: return emptyList()
        return all.mapNotNull { other ->
            if (other.id == place.id) return@mapNotNull null
            val otherLat = other.latitude ?: return@mapNotNull null
            val otherLng = other.longitude ?: return@mapNotNull null
            val distance = distanceMeters(lat, lng, otherLat, otherLng)
            if (distance <= radiusMeters) NearbyPending(other, distance) else null
        }.sortedBy { it.distanceMeters }
    }

    /** Pending places that sit within the duplicate radius of another pending place. */
    fun overlaps(
        all: List<PendingPlace>,
        radiusMeters: Double = DUPLICATE_RADIUS_METERS,
    ): Map<String, List<NearbyPending>> =
        all.mapNotNull { place ->
            val near = pendingNear(place, all, radiusMeters)
            if (near.isEmpty()) null else place.id to near
        }.toMap()

    /** Published places from the nearby search, without the reviewed place itself. */
    fun publishedNear(
        place: PendingPlace,
        published: List<PendingPlace>,
        radiusMeters: Double = PUBLISHED_RADIUS_METERS,
    ): List<NearbyPublished> {
        val lat = place.latitude ?: return emptyList()
        val lng = place.longitude ?: return emptyList()
        return published.mapNotNull { other ->
            if (other.id == place.id) return@mapNotNull null
            val otherLat = other.latitude ?: return@mapNotNull null
            val otherLng = other.longitude ?: return@mapNotNull null
            val distance = distanceMeters(lat, lng, otherLat, otherLng)
            if (distance <= radiusMeters) NearbyPublished(other, distance) else null
        }.sortedBy { it.distanceMeters }
    }

    fun distanceText(meters: Double): String = when {
        meters < 1.0 -> "أقل من متر"
        meters < 1000.0 -> "${max(1, meters.roundToInt())} م"
        else -> String.format(Locale.US, "%.1f كم", meters / 1000.0)
    }

    fun nearbyLine(name: String, distanceMeters: Double): String =
        "يبعد ${distanceText(distanceMeters)} عن «${name.ifBlank { "مكان قريب" }}»"
}

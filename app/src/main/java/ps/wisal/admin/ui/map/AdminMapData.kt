package ps.wisal.admin.ui.map

import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import ps.wisal.admin.core.PendingPlace

/**
 * Pure map data for the admin MapLibre map: style URLs, layer ids and the
 * GeoJSON built from the pending suggestions already loaded by the app.
 *
 * Tiles come from OpenFreeMap (no API key); data is © OpenStreetMap contributors
 * (ODbL). Attribution must stay visible on the map.
 */
object AdminMapData {
    const val STYLE_LIGHT_URL = "https://tiles.openfreemap.org/styles/positron"
    const val STYLE_DARK_URL = "https://tiles.openfreemap.org/styles/dark"
    const val ATTRIBUTION_URL = "https://www.openstreetmap.org/copyright"
    // Required by OpenFreeMap/OpenMapTiles/OpenStreetMap; shown as two lines on the map.
    const val ATTRIBUTION_TEXT =
        "\u2066OpenFreeMap © OpenMapTiles\u2069\n\u2066Data from OpenStreetMap\u2069"

    // Hide MapLibre's logo watermark; our own chip shows the required
    // OpenFreeMap/OpenStreetMap attribution.
    const val SHOW_MAPLIBRE_LOGO = false

    const val SOURCE_ID = "wisal-admin-pending"
    const val LAYER_HALO = "wisal-admin-pending-halo"
    const val LAYER_BASE = "wisal-admin-pending-dots"
    const val LAYER_SELECTED = "wisal-admin-pending-selected"
    const val PROPERTY_ID = "id"
    const val PROPERTY_TINT = "tint"

    fun styleUrl(dark: Boolean): String = if (dark) STYLE_DARK_URL else STYLE_LIGHT_URL

    fun featureCollection(
        places: List<PendingPlace>,
        overlappingIds: Set<String>,
        okHex: String,
        duplicateHex: String,
    ): FeatureCollection {
        val features = places.mapNotNull { place ->
            val latitude = place.latitude ?: return@mapNotNull null
            val longitude = place.longitude ?: return@mapNotNull null
            Feature.fromGeometry(Point.fromLngLat(longitude, latitude)).apply {
                addStringProperty(PROPERTY_ID, place.id)
                addStringProperty(
                    PROPERTY_TINT,
                    if (place.id in overlappingIds) duplicateHex else okHex,
                )
            }
        }
        return FeatureCollection.fromFeatures(features)
    }

    fun placeIdFromFeature(feature: Feature?): String? =
        feature?.getStringProperty(PROPERTY_ID)?.takeIf { it.isNotBlank() }
}

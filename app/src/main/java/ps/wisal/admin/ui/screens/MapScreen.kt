package ps.wisal.admin.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import ps.wisal.admin.core.AdminUser
import ps.wisal.admin.core.GeoRules
import ps.wisal.admin.core.NearbyPending
import ps.wisal.admin.core.PendingPlace
import ps.wisal.admin.core.TimeText
import ps.wisal.admin.ui.components.EmptyState
import ps.wisal.admin.ui.components.ErrorNotice
import ps.wisal.admin.ui.components.MapIcon
import ps.wisal.admin.ui.components.PrimaryButton
import ps.wisal.admin.ui.components.QuietChip
import ps.wisal.admin.ui.components.ScreenHeader
import ps.wisal.admin.ui.map.AdminMapData
import ps.wisal.admin.ui.theme.Tone
import ps.wisal.admin.ui.theme.toneColor

private const val MAP_STYLE_TIMEOUT_MS = 12_000L
private const val MAP_AMBIENT_CACHE_BYTES = 16L * 1024 * 1024
private val mapCacheLimitApplied = AtomicBoolean(false)

private const val GAZA_ZOOM = 9.7
private const val MIN_ZOOM = 8.0
private const val MAX_ZOOM = 17.0

/**
 * The map tab: pending suggestions plotted over Gaza. Teal dots are normal
 * suggestions; clay dots sit within 100 m of another pending suggestion and
 * carry a duplicate warning before the reviewer opens them.
 */
@Composable
fun MapScreen(
    user: AdminUser?,
    items: List<PendingPlace>,
    loading: Boolean,
    refreshing: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onOpenPlace: (PendingPlace) -> Unit,
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val places = remember(items) { items.filter { it.latitude != null && it.longitude != null } }
    val overlaps = remember(items) { GeoRules.overlaps(items) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var mapFailed by remember { mutableStateOf(false) }
    var retryToken by remember { mutableStateOf(0) }

    LaunchedEffect(places) {
        if (selectedId != null && places.none { it.id == selectedId }) selectedId = null
    }
    val selected = places.firstOrNull { it.id == selectedId }
    val countLine = when {
        loading && items.isEmpty() -> "جارٍ تحميل الأماكن المقترحة"
        places.isEmpty() -> "لا أماكن بإحداثيات دقيقة"
        else -> buildString {
            append("${places.size} ${if (places.size == 1) "مكان" else "أماكن"} بانتظار المراجعة")
            if (overlaps.isNotEmpty()) append(" · ${overlaps.size} تكرار محتمل")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
        ) {
            ScreenHeader(
                title = "خريطة الاقتراحات",
                subtitle = countLine,
                user = user,
                onAccount = onAccount,
                onRefresh = onRefresh,
                refreshing = refreshing || loading,
            )
            Spacer(Modifier.height(8.dp))
        }

        if (error != null && items.isNotEmpty()) {
            ErrorNotice(
                message = error,
                onRetry = onRefresh,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(8.dp))
        }

        when {
            loading && items.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            error != null && items.isEmpty() -> Column {
                ErrorNotice(
                    message = error,
                    onRetry = onRefresh,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                EmptyState(
                    title = "لم نتمكن من جلب الأماكن",
                    hint = "تحقق من الاتصال ثم أعد المحاولة.",
                    icon = MapIcon,
                )
            }

            places.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = "لا أماكن على الخريطة",
                    hint = "الاقتراحات التي تحمل إحداثيات دقيقة تظهر هنا.",
                    icon = MapIcon,
                    actionLabel = "تحديث",
                    onAction = onRefresh,
                )
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                ) {
                    val cardShape = RoundedCornerShape(24.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isSystemInDarkTheme()) Modifier else Modifier.shadow(1.dp, cardShape, clip = false))
                            .clip(cardShape)
                            .background(MaterialTheme.colorScheme.surface),
                    ) {
                        if (mapFailed) {
                            MapFallback(
                                places = places,
                                overlaps = overlaps,
                                onRetry = {
                                    mapFailed = false
                                    retryToken += 1
                                },
                                onSelect = { selectedId = it.id },
                                onOpenPlace = onOpenPlace,
                            )
                        } else {
                            key(retryToken) {
                                PendingMap(
                                    places = places,
                                    overlappingIds = overlaps.keys,
                                    selectedId = selectedId,
                                    onSelect = { selectedId = it },
                                    onLoadFailed = { mapFailed = true },
                                )
                            }
                            Text(
                                text = "${places.size} على الخريطة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                            MapAttribution(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(20.dp),
                            )
                        }
                    }
                }

                if (selected == null) {
                    Text(
                        text = "اضغط على نقطة في الخريطة لمراجعة الاقتراح قبل اعتماده.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                    )
                } else {
                    SelectedPlaceCard(
                        place = selected,
                        nearby = overlaps[selected.id].orEmpty(),
                        onOpen = { onOpenPlace(selected) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedPlaceCard(
    place: PendingPlace,
    nearby: List<NearbyPending>,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (isSystemInDarkTheme()) 0.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val line = listOfNotNull(place.locationLine, place.categoryLabel).joinToString(" · ")
                if (line.isNotBlank()) {
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TimeText.relative(place.createdAt)?.let {
                    Text(
                        text = "اقترحه ${place.suggestedBy ?: "عضو من المجتمع"} · $it",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (nearby.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "تكرار محتمل: ${GeoRules.nearbyLine(nearby.first().place.name, nearby.first().distanceMeters)}" +
                            if (nearby.size > 1) " و${nearby.size - 1} ${if (nearby.size - 1 == 1) "مكان آخر" else "أماكن أخرى"}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = toneColor(Tone.AMBER),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            PrimaryButton(
                text = "مراجعة",
                onClick = onOpen,
            )
        }
    }
}

@Composable
private fun MapFallback(
    places: List<PendingPlace>,
    overlaps: Map<String, List<NearbyPending>>,
    onRetry: () -> Unit,
    onSelect: (PendingPlace) -> Unit,
    onOpenPlace: (PendingPlace) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تعذّر تحميل الخريطة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "قد لا يوجد اتصال الآن. القائمة ما زالت متاحة:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            PrimaryButton(text = "إعادة المحاولة", onClick = onRetry)
        }
        places.forEach { place ->
            val near = overlaps[place.id].orEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(role = Role.Button) {
                        onSelect(place)
                        onOpenPlace(place)
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(place.locationLine, place.coordinateText).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (near.isNotEmpty()) {
                        Text(
                            text = "تكرار محتمل: ${GeoRules.nearbyLine(near.first().place.name, near.first().distanceMeters)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = toneColor(Tone.AMBER),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                QuietChip(text = place.categoryLabel)
            }
        }
    }
}

@Composable
private fun MapAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = AdminMapData.ATTRIBUTION_TEXT,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .clickable(role = Role.Button) {
                runCatching { uriHandler.openUri(AdminMapData.ATTRIBUTION_URL) }
            }
            .padding(horizontal = 8.dp, vertical = 5.dp),
    )
}

@Composable
private fun PendingMap(
    places: List<PendingPlace>,
    overlappingIds: Set<String>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onLoadFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val darkTheme = isSystemInDarkTheme()

    val okHex = hexColor(MaterialTheme.colorScheme.primary)
    val duplicateHex = hexColor(MaterialTheme.colorScheme.secondary)

    val latestPlaces = rememberUpdatedState(places)
    val latestOverlaps = rememberUpdatedState(overlappingIds)
    val latestSelected = rememberUpdatedState(selectedId)
    val latestOnSelect = rememberUpdatedState(onSelect)
    val latestOnLoadFailed = rememberUpdatedState(onLoadFailed)
    val latestOkHex = rememberUpdatedState(okHex)
    val latestDuplicateHex = rememberUpdatedState(duplicateHex)

    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        applyMapCacheLimit(context.applicationContext)
        MapView(context).apply { onCreate(null) }
    }
    val destroyed = remember { AtomicBoolean(false) }
    val styleRequest = remember { AtomicInteger(0) }

    var mapReady by remember { mutableStateOf(false) }
    var styleReady by remember { mutableStateOf(false) }
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleInstance by remember { mutableStateOf<Style?>(null) }
    var outsideTarget by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        val failListener = MapView.OnDidFailLoadingMapListener {
            if (!destroyed.get()) latestOnLoadFailed.value()
        }
        mapView.addOnDidFailLoadingMapListener(failListener)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            destroyed.set(true)
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.removeOnDidFailLoadingMapListener(failListener)
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapReady, darkTheme, okHex, duplicateHex) {
        val map = mapInstance ?: return@LaunchedEffect
        if (destroyed.get()) return@LaunchedEffect
        val requestId = styleRequest.incrementAndGet()
        var loaded = false
        styleReady = false
        styleInstance = null
        val styleUrl = AdminMapData.styleUrl(darkTheme)
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            if (destroyed.get() || styleRequest.get() != requestId) return@setStyle
            loaded = true
            installLayers(
                style = style,
                places = latestPlaces.value,
                overlappingIds = latestOverlaps.value,
                selectedId = latestSelected.value,
                okHex = latestOkHex.value,
                duplicateHex = latestDuplicateHex.value,
            )
            styleInstance = style
            styleReady = true
        }
        delay(MAP_STYLE_TIMEOUT_MS)
        if (!loaded && !destroyed.get() && styleRequest.get() == requestId) {
            latestOnLoadFailed.value()
        }
    }

    LaunchedEffect(styleReady, places, overlappingIds) {
        if (!styleReady) return@LaunchedEffect
        val source = styleInstance?.getSourceAs<GeoJsonSource>(AdminMapData.SOURCE_ID) ?: return@LaunchedEffect
        source.setGeoJson(
            AdminMapData.featureCollection(
                places = places,
                overlappingIds = overlappingIds,
                okHex = latestOkHex.value,
                duplicateHex = latestDuplicateHex.value,
            ),
        )
    }

    LaunchedEffect(styleReady, selectedId) {
        if (!styleReady) return@LaunchedEffect
        val style = styleInstance ?: return@LaunchedEffect
        applySelection(style, selectedId)
    }

    LaunchedEffect(outsideTarget) {
        val point = outsideTarget ?: return@LaunchedEffect
        delay(700)
        val (lat, lng) = GeoRules.clampToGaza(point.first, point.second)
        runCatching {
            mapInstance?.animateCamera(
                CameraUpdateFactory.newLatLng(LatLng(lat, lng)),
                500,
            )
        }
        outsideTarget = null
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                mapView.contentDescription =
                    "خريطة الاقتراحات المعلّقة في قطاع غزة. اضغط على نقطة لاختيار اقتراح."
                mapView.getMapAsync { map ->
                    if (destroyed.get()) return@getMapAsync
                    map.uiSettings.apply {
                        setCompassEnabled(false)
                        setRotateGesturesEnabled(false)
                        setTiltGesturesEnabled(false)
                        // Our own chip shows the required OpenFreeMap/OSM attribution;
                        // the MapLibre logo watermark stays hidden.
                        setAttributionEnabled(false)
                        setLogoEnabled(AdminMapData.SHOW_MAPLIBRE_LOGO)
                    }
                    map.setMinZoomPreference(MIN_ZOOM)
                    map.setMaxZoomPreference(MAX_ZOOM)
                    map.setLatLngBoundsForCameraTarget(
                        LatLngBounds.from(
                            GeoRules.GAZA_NORTH + GeoRules.PAN_MARGIN_DEGREES,
                            GeoRules.GAZA_EAST + GeoRules.PAN_MARGIN_DEGREES,
                            GeoRules.GAZA_SOUTH - GeoRules.PAN_MARGIN_DEGREES,
                            GeoRules.GAZA_WEST - GeoRules.PAN_MARGIN_DEGREES,
                        ),
                    )
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(GeoRules.GAZA_CENTER_LAT, GeoRules.GAZA_CENTER_LNG))
                        .zoom(GAZA_ZOOM)
                        .build()
                    val points = latestPlaces.value
                    if (points.isNotEmpty()) {
                        runCatching {
                            val builder = LatLngBounds.Builder()
                            points.forEach { place ->
                                val lat = place.latitude
                                val lng = place.longitude
                                if (lat != null && lng != null) builder.include(LatLng(lat, lng))
                            }
                            map.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 110))
                        }
                    }
                    map.addOnMapClickListener { latLng ->
                        val screenPoint = map.projection.toScreenLocation(latLng)
                        val feature = map.queryRenderedFeatures(
                            screenPoint,
                            AdminMapData.LAYER_BASE,
                            AdminMapData.LAYER_SELECTED,
                        ).firstOrNull { AdminMapData.placeIdFromFeature(it) != null }
                        val placeId = AdminMapData.placeIdFromFeature(feature)
                        if (placeId == null) {
                            false
                        } else {
                            latestPlaces.value.firstOrNull { it.id == placeId }?.let { place ->
                                val lat = place.latitude
                                val lng = place.longitude
                                if (lat != null && lng != null) {
                                    map.animateCamera(
                                        CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 14.5),
                                        400,
                                    )
                                }
                            }
                            latestOnSelect.value(placeId)
                            true
                        }
                    }
                    map.addOnCameraIdleListener {
                        val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                        val inside = GeoRules.isInsideGaza(target.latitude, target.longitude)
                        outsideTarget = if (inside) null else target.latitude to target.longitude
                    }
                    mapInstance = map
                    mapReady = true
                }
                mapView
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (!styleReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "جارٍ تحميل الخريطة…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = outsideTarget != null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp)
                .padding(bottom = 58.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = "نطاق الخريطة: قطاع غزة فقط — نعيد التمركز",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

private fun hexColor(color: Color): String =
    String.format(Locale.US, "#%06X", color.toArgb() and 0xFFFFFF)

private fun installLayers(
    style: Style,
    places: List<PendingPlace>,
    overlappingIds: Set<String>,
    selectedId: String?,
    okHex: String,
    duplicateHex: String,
) {
    style.addSource(
        GeoJsonSource(
            AdminMapData.SOURCE_ID,
            AdminMapData.featureCollection(places, overlappingIds, okHex, duplicateHex),
        ),
    )

    val noSelection = Expression.eq(Expression.get(AdminMapData.PROPERTY_ID), "")
    val selectedFilter = selectedId?.let { id ->
        Expression.eq(Expression.get(AdminMapData.PROPERTY_ID), id)
    } ?: noSelection
    val tint = Expression.get(AdminMapData.PROPERTY_TINT)

    val haloLayer = CircleLayer(AdminMapData.LAYER_HALO, AdminMapData.SOURCE_ID).withProperties(
        PropertyFactory.circleColor(tint),
        PropertyFactory.circleOpacity(0.22f),
        PropertyFactory.circleRadius(18f),
        PropertyFactory.circleStrokeWidth(0f),
    ).withFilter(selectedFilter)

    val baseLayer = CircleLayer(AdminMapData.LAYER_BASE, AdminMapData.SOURCE_ID).withProperties(
        PropertyFactory.circleColor(tint),
        PropertyFactory.circleRadius(7.5f),
        PropertyFactory.circleStrokeColor("#FFFFFF"),
        PropertyFactory.circleStrokeWidth(2f),
        PropertyFactory.circleOpacity(0.95f),
    )

    val selectedLayer = CircleLayer(AdminMapData.LAYER_SELECTED, AdminMapData.SOURCE_ID).withProperties(
        PropertyFactory.circleColor(tint),
        PropertyFactory.circleRadius(10.5f),
        PropertyFactory.circleStrokeColor("#FFFFFF"),
        PropertyFactory.circleStrokeWidth(3f),
    ).withFilter(selectedFilter)

    style.addLayer(haloLayer)
    style.addLayer(baseLayer)
    style.addLayer(selectedLayer)
}

private fun applySelection(style: Style, selectedId: String?) {
    val filter = if (selectedId == null) {
        Expression.eq(Expression.get(AdminMapData.PROPERTY_ID), "")
    } else {
        Expression.eq(Expression.get(AdminMapData.PROPERTY_ID), selectedId)
    }
    style.getLayerAs<CircleLayer>(AdminMapData.LAYER_HALO)?.setFilter(filter)
    style.getLayerAs<CircleLayer>(AdminMapData.LAYER_SELECTED)?.setFilter(filter)
}

private fun applyMapCacheLimit(context: Context) {
    if (!mapCacheLimitApplied.compareAndSet(false, true)) return
    runCatching {
        OfflineManager.getInstance(context).setMaximumAmbientCacheSize(
            MAP_AMBIENT_CACHE_BYTES,
            object : OfflineManager.FileSourceCallback {
                override fun onSuccess() = Unit
                override fun onError(message: String) = Unit
            },
        )
    }
}

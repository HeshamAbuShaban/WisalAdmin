package ps.wisal.admin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ps.wisal.admin.core.AdminUser
import ps.wisal.admin.core.GeoRules
import ps.wisal.admin.core.NearbyPending
import ps.wisal.admin.core.PendingPlace
import ps.wisal.admin.core.TimeText
import ps.wisal.admin.ui.components.EmptyState
import ps.wisal.admin.ui.components.ErrorNotice
import ps.wisal.admin.ui.components.QuietChip
import ps.wisal.admin.ui.components.ScreenHeader
import ps.wisal.admin.ui.components.SkeletonList
import ps.wisal.admin.ui.components.SoftCard
import ps.wisal.admin.ui.components.ToneBadge
import ps.wisal.admin.ui.theme.Tone

@Composable
fun ReviewScreen(
    user: AdminUser?,
    items: List<PendingPlace>,
    loading: Boolean,
    refreshing: Boolean,
    loadingMore: Boolean,
    error: String?,
    hasMore: Boolean,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenPlace: (PendingPlace) -> Unit,
    onAccount: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val overlaps = remember(items) { GeoRules.overlaps(items) }
    val countLine = when {
        loading && items.isEmpty() -> "جارٍ تحميل الأماكن المقترحة"
        items.isEmpty() -> "لا أماكن بانتظار المراجعة"
        else -> buildString {
            append("${items.size} ${if (items.size == 1) "مكان" else "أماكن"} بانتظار قرارك")
            if (overlaps.isNotEmpty()) append(" · ${overlaps.size} تكرار محتمل")
        }
    }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "طابور المراجعة",
                subtitle = countLine,
                user = user,
                onAccount = onAccount,
                onRefresh = onRefresh,
                refreshing = refreshing || loading,
            )
            Spacer(Modifier.height(8.dp))
        }
        if (error != null && items.isNotEmpty()) {
            item(key = "error-banner") { ErrorNotice(message = error, onRetry = onRefresh) }
        }
        when {
            loading && items.isEmpty() -> item(key = "skeleton") { SkeletonList(count = 3, modifier = Modifier.padding(top = 4.dp)) }
            error != null && items.isEmpty() -> item(key = "error-empty") {
                Column {
                    ErrorNotice(message = error, onRetry = onRefresh)
                    EmptyState(
                        title = "لم نتمكن من جلب القائمة",
                        hint = "تحقق من الاتصال ثم أعد المحاولة.",
                        icon = Icons.Outlined.Place,
                    )
                }
            }
            items.isEmpty() -> item(key = "empty") {
                EmptyState(
                    title = "طابور المراجعة فارغ",
                    hint = "كل الاقتراحات رُوجعت. عد إلى هنا عند وصول اقتراح جديد.",
                    icon = Icons.Outlined.Place,
                    actionLabel = "تحديث",
                    onAction = onRefresh,
                )
            }
            else -> {
                items(items = items, key = { it.id }) { place ->
                    PlaceQueueCard(
                        place = place,
                        nearby = overlaps[place.id].orEmpty(),
                        onClick = { onOpenPlace(place) },
                    )
                }
                if (hasMore) {
                    item(key = "load-more") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(onClick = onLoadMore, enabled = !loadingMore) {
                                Text(
                                    text = if (loadingMore) "جارٍ التحميل…" else "تحميل المزيد",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaceQueueCard(
    place: PendingPlace,
    nearby: List<NearbyPending>,
    onClick: () -> Unit,
) {
    val description = buildString {
        append("مراجعة ")
        append(place.name)
        place.locationLine?.let { append("، $it") }
        append("، ${place.categoryLabel}")
    }
    SoftCard(
        onClick = onClick,
        contentDescription = description,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = place.categoryLabel.trim().firstOrNull()?.toString() ?: "م",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    if (place.locationLine != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = place.locationLine!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    TimeText.relative(place.createdAt)?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    QuietChip(text = place.categoryLabel)
                }
            }
            if (nearby.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ToneBadge(label = "تكرار محتمل", tone = Tone.AMBER)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = GeoRules.nearbyLine(nearby.first().place.name, nearby.first().distanceMeters) +
                            if (nearby.size > 1) " و${nearby.size - 1} ${if (nearby.size - 1 == 1) "مكان آخر" else "أماكن أخرى"}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (place.availableServices.isNotEmpty() || place.photoCount > 0) {
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    place.availableServices.forEach { flag ->
                        QuietChip(text = flag.label)
                    }
                    if (place.photoCount > 0) {
                        QuietChip(text = "${place.photoCount} صور")
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = place.suggestedBy?.let { "اقترحه $it" } ?: "اقتراح عضو من المجتمع",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "مراجعة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

package ps.wisal.admin.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ps.wisal.admin.core.GeoRules
import ps.wisal.admin.core.NearbyPending
import ps.wisal.admin.core.NearbyPublished
import ps.wisal.admin.core.PendingPlace
import ps.wisal.admin.core.ReportItem
import ps.wisal.admin.core.ReportStatus
import ps.wisal.admin.core.TimeText
import ps.wisal.admin.ui.components.BackRow
import ps.wisal.admin.ui.components.InfoRow
import ps.wisal.admin.ui.components.PrimaryButton
import ps.wisal.admin.ui.components.QuietChip
import ps.wisal.admin.ui.components.QuietOutlinedButton
import ps.wisal.admin.ui.components.ServiceTile
import ps.wisal.admin.ui.components.SoftCard
import ps.wisal.admin.ui.components.ToneBadge
import ps.wisal.admin.ui.theme.Tone

@Composable
fun PlaceDetailScreen(
    place: PendingPlace,
    nearbyPending: List<NearbyPending> = emptyList(),
    nearbyPublished: List<NearbyPublished> = emptyList(),
    nearbyLoading: Boolean = false,
    nearbyError: String? = null,
    onRetryNearby: () -> Unit = {},
    onOpenPlace: (PendingPlace) -> Unit = {},
    onBack: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BackRow(
                title = "مراجعة مكان",
                onBack = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 8.dp, end = 20.dp, top = 8.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ToneBadge(label = "بانتظار المراجعة", tone = Tone.AMBER)
                    Spacer(Modifier.width(8.dp))
                    QuietChip(text = place.categoryLabel)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (place.locationLine != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = place.locationLine!!,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(20.dp))

                if (nearbyPending.isNotEmpty() || nearbyPublished.isNotEmpty() || nearbyLoading || nearbyError != null) {
                    NearbyCard(
                        place = place,
                        nearbyPending = nearbyPending,
                        nearbyPublished = nearbyPublished,
                        nearbyLoading = nearbyLoading,
                        nearbyError = nearbyError,
                        onRetry = onRetryNearby,
                        onOpenPlace = onOpenPlace,
                    )
                    Spacer(Modifier.height(14.dp))
                }

                SoftCard {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        SectionLabel("المعلومات")
                        InfoRow(label = "التصنيف", value = place.categoryLabel)
                        InfoRow(label = "المنطقة", value = place.area)
                        InfoRow(label = "العلامة", value = place.landmark)
                        InfoRow(label = "تفاصيل العنوان", value = place.addressDetails)
                        InfoRow(label = "الوصف", value = place.description ?: "لم يكتب المقترح وصفاً.")
                        InfoRow(label = "أضافه", value = place.suggestedBy ?: "عضو من المجتمع")
                        InfoRow(label = "الوقت", value = TimeText.relative(place.createdAt))
                        if (place.photoCount > 0) {
                            InfoRow(label = "الصور", value = "${place.photoCount} صورة مرفقة")
                        }
                        InfoRow(label = "ملاحظة", value = place.extraNote)
                    }
                }
                Spacer(Modifier.height(14.dp))

                SoftCard {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        SectionLabel("الخدمات")
                        Spacer(Modifier.height(10.dp))
                        place.services.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { flag ->
                                    ServiceTile(flag = flag, modifier = Modifier.weight(1f))
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                if (place.coordinateText != null || place.contactPhone != null || place.contactWebsite != null) {
                    Spacer(Modifier.height(14.dp))
                    SoftCard {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                            SectionLabel("الموقع والتواصل")
                            InfoRow(label = "الإحداثيات", value = place.coordinateText)
                            InfoRow(label = "الهاتف", value = place.contactPhone)
                            InfoRow(label = "الموقع", value = place.contactWebsite)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            BottomActionBar {
                PrimaryButton(
                    text = "اعتماد ونشر",
                    onClick = onApprove,
                    modifier = Modifier.weight(1f),
                )
                QuietOutlinedButton(
                    text = "رفض",
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
fun ReportDetailScreen(
    report: ReportItem,
    onBack: () -> Unit,
    onResolve: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pending = report.status == ReportStatus.PENDING
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BackRow(
                title = "مراجعة بلاغ",
                onBack = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 8.dp, end = 20.dp, top = 8.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                ToneBadge(label = report.status.label, tone = reportStatusTone(report.status))
                Spacer(Modifier.height(14.dp))
                Text(
                    text = report.reasonLabel,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (report.targetLine != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = report.targetLine!!,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(20.dp))

                SoftCard {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        SectionLabel("تفاصيل البلاغ")
                        Text(
                            text = report.details ?: "لم يكتب المُبلِّغ تفاصيل إضافية.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (report.details != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        InfoRow(label = "المُبلِّغ", value = report.reporterName ?: "عضو من المجتمع")
                        InfoRow(label = "الوقت", value = TimeText.relative(report.createdAt))
                    }
                }
                Spacer(Modifier.height(14.dp))

                SoftCard {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        SectionLabel("المحتوى المبلَّغ عنه")
                        InfoRow(label = "النوع", value = report.targetTypeLabel)
                        InfoRow(label = "العنوان", value = report.targetLabel ?: "غير متوفر")
                        InfoRow(
                            label = "النص",
                            value = report.targetSnippet ?: report.details ?: "لا يوجد نص ظاهر لهذا المحتوى.",
                        )
                        InfoRow(label = "المعرّف", value = report.targetId?.take(12))
                    }
                }

                if (!pending) {
                    Spacer(Modifier.height(14.dp))
                    SoftCard {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                            SectionLabel("قرار المعالجة")
                            InfoRow(label = "الحالة", value = report.status.label)
                            InfoRow(label = "الملاحظة", value = report.resolutionNote ?: "بلا ملاحظة")
                            InfoRow(label = "عالجه", value = report.handledBy)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            if (pending) {
                BottomActionBar {
                    PrimaryButton(
                        text = "معالجة البلاغ",
                        onClick = onResolve,
                        modifier = Modifier.weight(1f),
                    )
                    QuietOutlinedButton(
                        text = "تجاهل",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NearbyCard(
    place: PendingPlace,
    nearbyPending: List<NearbyPending>,
    nearbyPublished: List<NearbyPublished>,
    nearbyLoading: Boolean,
    nearbyError: String?,
    onRetry: () -> Unit,
    onOpenPlace: (PendingPlace) -> Unit,
) {
    SoftCard {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToneBadge(label = "تكرار محتمل", tone = Tone.AMBER)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "اقتراحات خلال 100 م · أماكن منشورة خلال 150 م",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (nearbyPending.isNotEmpty() || nearbyPublished.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LocationSketch(
                    place = place,
                    pending = nearbyPending,
                    published = nearbyPublished,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SketchLegend(color = MaterialTheme.colorScheme.onSurface, label = "هذا المكان")
                    SketchLegend(color = MaterialTheme.colorScheme.primary, label = "منشور قريب")
                    SketchLegend(color = MaterialTheme.colorScheme.secondary, label = "اقتراح قريب")
                }
            }
            if (nearbyLoading) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "جارٍ التحقق من الأماكن المنشورة القريبة…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (nearbyError != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = nearbyError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onRetry) {
                    Text("إعادة المحاولة")
                }
            }
            nearbyPublished.forEach { item ->
                // Published places are read-only here: no approve/reject actions.
                NearbyRow(
                    place = item.place,
                    note = "منشور · ${GeoRules.distanceText(item.distanceMeters)}",
                    tint = MaterialTheme.colorScheme.primary,
                    onOpen = null,
                )
            }
            nearbyPending.forEach { item ->
                NearbyRow(
                    place = item.place,
                    note = "بانتظار المراجعة · ${GeoRules.distanceText(item.distanceMeters)}",
                    tint = MaterialTheme.colorScheme.secondary,
                    onOpen = { onOpenPlace(item.place) },
                )
            }
            if (nearbyPublished.isEmpty() && nearbyPending.isEmpty() && !nearbyLoading && nearbyError == null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "لا توجد أماكن أخرى ضمن نطاق الفحص.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A small no-map sketch: 100 m ring, the reviewed place, and nearby dots. */
@Composable
private fun LocationSketch(
    place: PendingPlace,
    pending: List<NearbyPending>,
    published: List<NearbyPublished>,
    modifier: Modifier = Modifier,
) {
    val centerLat = place.latitude ?: return
    val centerLng = place.longitude ?: return
    val ringColor = MaterialTheme.colorScheme.outline
    val centerColor = MaterialTheme.colorScheme.onSurface
    val publishedColor = MaterialTheme.colorScheme.primary
    val pendingColor = MaterialTheme.colorScheme.secondary
    val ringRadius = GeoRules.DUPLICATE_RADIUS_METERS
    val maxDistance = maxOf(
        ringRadius,
        pending.maxOfOrNull { it.distanceMeters } ?: 0.0,
        published.maxOfOrNull { it.distanceMeters } ?: 0.0,
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val usable = minOf(size.width, size.height) / 2f - 14.dp.toPx()
        val scale = usable / maxDistance.toFloat()
        drawCircle(
            color = ringColor.copy(alpha = 0.7f),
            radius = (ringRadius * scale).toFloat(),
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx()),
        )
        fun dot(lat: Double?, lng: Double?, color: Color, radiusDp: Float) {
            if (lat == null || lng == null) return
            val offset = GeoRules.offsetMeters(centerLat, centerLng, lat, lng)
            val x = (cx + offset.eastMeters.toFloat() * scale).coerceIn(10.dp.toPx(), size.width - 10.dp.toPx())
            val y = (cy - offset.northMeters.toFloat() * scale).coerceIn(10.dp.toPx(), size.height - 10.dp.toPx())
            drawCircle(color = color, radius = radiusDp.dp.toPx(), center = Offset(x, y))
        }
        published.forEach { item -> dot(item.place.latitude, item.place.longitude, publishedColor, 5f) }
        pending.forEach { item -> dot(item.place.latitude, item.place.longitude, pendingColor, 5f) }
        drawCircle(color = centerColor, radius = 6.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
    }
}

@Composable
private fun SketchLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NearbyRow(
    place: PendingPlace,
    note: String,
    tint: Color,
    onOpen: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(tint),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = place.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onOpen != null) {
            Text(
                text = "عرض",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 6.dp, top = 4.dp),
    )
}

@Composable
private fun BottomActionBar(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (dark) Modifier else Modifier.shadow(8.dp, shape, clip = false)),
        color = MaterialTheme.colorScheme.surface,
        shape = shape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

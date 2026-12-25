package ps.wisal.admin.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

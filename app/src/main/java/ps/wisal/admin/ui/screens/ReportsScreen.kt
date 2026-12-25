package ps.wisal.admin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ps.wisal.admin.ListState
import ps.wisal.admin.core.AdminUser
import ps.wisal.admin.core.ReportItem
import ps.wisal.admin.core.ReportStatus
import ps.wisal.admin.core.TimeText
import ps.wisal.admin.ui.components.EmptyState
import ps.wisal.admin.ui.components.ErrorNotice
import ps.wisal.admin.ui.components.ScreenHeader
import ps.wisal.admin.ui.components.SkeletonList
import ps.wisal.admin.ui.components.SoftCard
import ps.wisal.admin.ui.components.ToneBadge
import ps.wisal.admin.ui.theme.Tone

@Composable
fun ReportsScreen(
    user: AdminUser?,
    filter: ReportStatus,
    current: ListState<ReportItem>,
    onFilter: (ReportStatus) -> Unit,
    onRefresh: () -> Unit,
    onOpenReport: (ReportItem) -> Unit,
    onAccount: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val subtitle = when {
        current.loading && current.items.isEmpty() -> "جارٍ تحميل البلاغات"
        current.items.isEmpty() -> "لا بلاغات في هذا التصنيف"
        else -> "${current.items.size} ${if (current.items.size == 1) "بلاغ" else "بلاغات"}"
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
                title = "البلاغات",
                subtitle = subtitle,
                user = user,
                onAccount = onAccount,
                onRefresh = onRefresh,
                refreshing = current.refreshing || current.loading,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportFilterChip("قيد الانتظار", filter == ReportStatus.PENDING) { onFilter(ReportStatus.PENDING) }
                ReportFilterChip("تمت المعالجة", filter == ReportStatus.RESOLVED) { onFilter(ReportStatus.RESOLVED) }
                ReportFilterChip("تم التجاهل", filter == ReportStatus.DISMISSED) { onFilter(ReportStatus.DISMISSED) }
            }
            Spacer(Modifier.height(4.dp))
        }
        if (current.error != null && current.items.isNotEmpty()) {
            item(key = "error-banner") { ErrorNotice(message = current.error, onRetry = onRefresh) }
        }
        when {
            current.loading && current.items.isEmpty() -> item(key = "skeleton") { SkeletonList(count = 3) }
            current.error != null && current.items.isEmpty() -> item(key = "error") {
                Column {
                    ErrorNotice(message = current.error, onRetry = onRefresh)
                    EmptyState(
                        title = "لم نتمكن من جلب البلاغات",
                        hint = "تحقق من الاتصال ثم أعد المحاولة.",
                        icon = Icons.Outlined.Warning,
                    )
                }
            }
            current.items.isEmpty() -> item(key = "empty") {
                EmptyState(
                    title = when (filter) {
                        ReportStatus.PENDING -> "لا بلاغات بانتظار المعالجة"
                        ReportStatus.RESOLVED -> "لا بلاغات معالَجة بعد"
                        ReportStatus.DISMISSED -> "لا بلاغات متجاهَلة"
                        ReportStatus.UNKNOWN -> "لا بلاغات"
                    },
                    hint = if (filter == ReportStatus.PENDING) "سيظهر هنا أي بلاغ جديد من الأعضاء." else "جرّب تصنيفاً آخر أو حدّث القائمة.",
                    icon = Icons.Outlined.Warning,
                    actionLabel = "تحديث",
                    onAction = onRefresh,
                )
            }
            else -> {
                items(items = current.items, key = { it.id }) { report ->
                    ReportQueueCard(
                        report = report,
                        showStatus = filter != ReportStatus.PENDING,
                        onClick = { onOpenReport(report) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .height(40.dp)
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = label
            },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReportQueueCard(
    report: ReportItem,
    showStatus: Boolean,
    onClick: () -> Unit,
) {
    val description = "بلاغ ${report.reasonLabel}" +
        (report.targetLine?.let { " على $it" } ?: "") +
        "، ${report.status.label}"
    SoftCard(onClick = onClick, contentDescription = description) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = report.reasonLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = report.targetLine ?: report.reasonLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                TimeText.relative(report.createdAt)?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            report.details?.let { details ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = report.reporterName?.let { "بلّغ: $it" } ?: "بلاغ عضو من المجتمع",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showStatus) {
                    ToneBadge(label = report.status.label, tone = reportStatusTone(report.status))
                }
            }
        }
    }
}

fun reportStatusTone(status: ReportStatus): Tone = when (status) {
    ReportStatus.PENDING -> Tone.AMBER
    ReportStatus.RESOLVED -> Tone.TEAL
    ReportStatus.DISMISSED -> Tone.NEUTRAL
    ReportStatus.UNKNOWN -> Tone.NEUTRAL
}

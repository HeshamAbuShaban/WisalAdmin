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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.List
import androidx.compose.material3.HorizontalDivider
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
import ps.wisal.admin.core.AuditEntry
import ps.wisal.admin.core.TimeText
import ps.wisal.admin.core.auditTargetLabel
import ps.wisal.admin.ui.components.EmptyState
import ps.wisal.admin.ui.components.ErrorNotice
import ps.wisal.admin.ui.components.ScreenHeader
import ps.wisal.admin.ui.components.SkeletonList
import ps.wisal.admin.ui.components.SoftCard
import ps.wisal.admin.ui.theme.Tone
import ps.wisal.admin.ui.theme.toneColor

private val auditFilters = listOf(
    null to "الكل",
    "place" to "الأماكن",
    "review" to "التقييمات",
    "status_report" to "تحديثات الحالة",
)

@Composable
fun AuditScreen(
    user: AdminUser?,
    filter: String?,
    current: ListState<AuditEntry>,
    onFilter: (String?) -> Unit,
    onRefresh: () -> Unit,
    onAccount: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val subtitle = when {
        current.loading && current.items.isEmpty() -> "جارٍ تحميل السجل"
        current.items.isEmpty() -> "لا قرارات مسجّلة"
        else -> "${current.items.size} ${if (current.items.size == 1) "قرار" else "قرارات"} حديثة"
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
                title = "سجل القرارات",
                subtitle = subtitle,
                user = user,
                onAccount = onAccount,
                onRefresh = onRefresh,
                refreshing = current.refreshing || current.loading,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                auditFilters.forEach { (value, label) ->
                    AuditFilterChip(label, filter == value) { onFilter(value) }
                }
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
                        title = "لم نتمكن من جلب السجل",
                        hint = "تحقق من الاتصال ثم أعد المحاولة.",
                        icon = Icons.Outlined.List,
                    )
                }
            }
            current.items.isEmpty() -> item(key = "empty") {
                EmptyState(
                    title = "السجل فارغ",
                    hint = "ستظهر هنا قرارات القبول والرفض والإخفاء والاستعادة.",
                    icon = Icons.Outlined.List,
                    actionLabel = "تحديث",
                    onAction = onRefresh,
                )
            }
            else -> item(key = "audit-card") {
                SoftCard {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                        current.items.forEachIndexed { index, entry ->
                            AuditRow(entry)
                            if (index != current.items.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    thickness = 1.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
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
            Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun AuditRow(entry: AuditEntry) {
    val tone = auditTone(entry)
    Column(modifier = Modifier.padding(vertical = 15.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(toneColor(tone)),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.actionLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val meta = listOfNotNull(
                    entry.targetLine,
                    entry.actorName?.let { "بواسطة $it" },
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            TimeText.relative(entry.createdAt)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        entry.reason?.let { reason ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 18.dp),
            )
        }
    }
}

private fun auditTone(entry: AuditEntry): Tone {
    val raw = (entry.actionRaw ?: entry.actionLabel).lowercase()
    return when {
        "reject" in raw || "رفض" in raw -> Tone.DANGER
        "hide" in raw || "hidden" in raw || "إخفاء" in raw -> Tone.CLAY
        "approve" in raw || "resolve" in raw || "restore" in raw || "اعتماد" in raw || "معالجة" in raw -> Tone.TEAL
        else -> Tone.NEUTRAL
    }
}

package ps.wisal.admin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import ps.wisal.admin.ActionKind
import ps.wisal.admin.ActionRequest
import ps.wisal.admin.ui.components.AdminTextField
import ps.wisal.admin.ui.components.ErrorNotice
import ps.wisal.admin.ui.components.PrimaryButton
import ps.wisal.admin.ui.components.QuietOutlinedButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminActionSheet(
    action: ActionRequest,
    note: String,
    hideTarget: Boolean,
    busy: Boolean,
    error: String?,
    onNoteChange: (String) -> Unit,
    onHideTargetChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fieldLabel = when (action.kind) {
        ActionKind.APPROVE_PLACE -> "ملاحظة للمقترح (اختياري)"
        ActionKind.REJECT_PLACE -> "سبب الرفض"
        ActionKind.RESOLVE_REPORT, ActionKind.DISMISS_REPORT -> "ملاحظة المعالجة (اختياري)"
    }
    val placeholder = when (action.kind) {
        ActionKind.APPROVE_PLACE -> "تم التحقق من الموقع والخدمات"
        ActionKind.REJECT_PLACE -> "مكرر مع مكان معتمد قريب"
        ActionKind.RESOLVE_REPORT -> "تم التحقق وإخفاء المحتوى المخالف"
        ActionKind.DISMISS_REPORT -> "البلاغ غير دقيق"
    }
    val description = when (action.kind) {
        ActionKind.APPROVE_PLACE -> "سيظهر «${action.targetTitle}» للجميع فوراً بعد الاعتماد."
        ActionKind.REJECT_PLACE -> "لن يظهر «${action.targetTitle}»، وسيُسجَّل السبب في سجل القرارات."
        ActionKind.RESOLVE_REPORT -> "سيُغلق البلاغ «${action.targetTitle}» كمعالَج."
        ActionKind.DISMISS_REPORT -> "سيُغلق البلاغ «${action.targetTitle}» كمتجاهَل."
    }
    val confirmLabel = when (action.kind) {
        ActionKind.APPROVE_PLACE -> "اعتماد ونشر"
        ActionKind.REJECT_PLACE -> "رفض المكان"
        ActionKind.RESOLVE_REPORT -> "معالجة البلاغ"
        ActionKind.DISMISS_REPORT -> "تجاهل البلاغ"
    }
    val fieldError = if (action.kind == ActionKind.REJECT_PLACE && error != null && note.isBlank()) error else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                text = action.kind.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            AdminTextField(
                value = note,
                onValueChange = onNoteChange,
                label = fieldLabel,
                placeholder = placeholder,
                error = fieldError,
                singleLine = false,
                minLines = 2,
                imeAction = ImeAction.Default,
            )

            if (!action.isPlace) {
                Spacer(Modifier.height(16.dp))
                val label = "إخفاء ${action.targetTypeLabel ?: "المحتوى"} المبلَّغ عنه"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .toggleable(
                            value = hideTarget,
                            role = Role.Switch,
                            onValueChange = onHideTargetChange,
                        )
                        .semantics { contentDescription = "$label. سيُخفى المحتوى فوراً من التطبيق العام." }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "إخفاء المحتوى فوراً من التطبيق العام",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = hideTarget, onCheckedChange = null)
                }
            }

            if (error != null && fieldError == null) {
                Spacer(Modifier.height(14.dp))
                ErrorNotice(message = error, onRetry = null)
            }
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuietOutlinedButton(
                    text = "إلغاء",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                )
                PrimaryButton(
                    text = confirmLabel,
                    onClick = onSubmit,
                    modifier = Modifier.weight(1f),
                    loading = busy,
                    destructive = action.kind == ActionKind.REJECT_PLACE,
                )
            }
        }
    }
}

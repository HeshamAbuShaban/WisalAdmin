package ps.wisal.admin.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ps.wisal.admin.core.AdminUser
import ps.wisal.admin.ui.components.AdminTextField
import ps.wisal.admin.ui.components.BrandMark
import ps.wisal.admin.ui.components.ErrorNotice
import ps.wisal.admin.ui.components.PrimaryButton

@Composable
fun LoginScreen(
    identifier: String,
    password: String,
    busy: Boolean,
    error: String?,
    message: String?,
    apiHost: String,
    onIdentifierChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = isSystemInDarkTheme()
    val bg = MaterialTheme.colorScheme.background
    val arcWash = MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.10f else 0.07f)
    val dotWash = MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg),
    ) {
        // One quiet brand moment: oversized Wisal arc watermark behind the top.
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .align(Alignment.TopCenter),
        ) {
            val stroke = 46.dp.toPx()
            drawArc(
                color = arcWash,
                startAngle = -65f,
                sweepAngle = 285f,
                useCenter = false,
                topLeft = Offset(size.width * 0.40f, -size.height * 0.18f),
                size = Size(size.width * 0.95f, size.width * 0.95f),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawCircle(
                color = dotWash,
                radius = 13.dp.toPx(),
                center = Offset(size.width * 0.16f, size.height * 0.66f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(36.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(modifier = Modifier.size(38.dp), strokeWidth = 3.dp)
                Spacer(Modifier.size(12.dp))
                Column {
                    Text(
                        text = "وِصال",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "لوحة الإشراف",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(48.dp))
            Text(
                text = "راجع، ثم قرّر.",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "سجّل الدخول لمراجعة الأماكن المقترحة والبلاغات.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(28.dp))

            val cardShape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (dark) Modifier else Modifier.shadow(1.dp, cardShape, clip = false))
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(22.dp),
            ) {
                AdminTextField(
                    value = identifier,
                    onValueChange = onIdentifierChange,
                    label = "البريد الإلكتروني أو رقم الهاتف",
                    placeholder = "name@example.com",
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                )
                Spacer(Modifier.height(18.dp))
                AdminTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = "كلمة المرور",
                    placeholder = "••••••••",
                    isPassword = true,
                    imeAction = ImeAction.Done,
                    onDone = onLogin,
                )
                if (error != null) {
                    Spacer(Modifier.height(14.dp))
                    ErrorNotice(message = error, onRetry = null)
                } else if (message != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(22.dp))
                PrimaryButton(
                    text = "دخول",
                    onClick = onLogin,
                    loading = busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(26.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    text = "للمشرفين والمديرين فقط · $apiHost",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = "بياناتك محفوظة على الجهاز مشفّرة\nولا تُستخدم حسابات الإدارة على الأجهزة المشتركة",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

package ps.wisal.admin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ps.wisal.admin.R

// Same brand family as the Wisal community app: sand, paper, ink, deep teal,
// clay. The admin client adds no new hue; state colours carry meaning only.
val Sand = Color(0xFFF5F1E8)
val Paper = Color(0xFFFFFCF5)
val Ink = Color(0xFF17201D)
val Teal = Color(0xFF0D5C4F)
val Clay = Color(0xFFA3541F)
val Sky = Color(0xFF2F628C)
val Success = Color(0xFF2F6B4F)
val Amber = Color(0xFF9A6A1C)
val Danger = Color(0xFFA64035)

internal val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2E8E0),
    onPrimaryContainer = Color(0xFF073B33),
    inversePrimary = Color(0xFF8FD3C3),
    secondary = Clay,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3DFCE),
    onSecondaryContainer = Color(0xFF4A2410),
    tertiary = Sky,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD7E4F0),
    onTertiaryContainer = Color(0xFF17344A),
    background = Sand,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEAE4D8),
    onSurfaceVariant = Color(0xFF56544C),
    surfaceTint = Teal,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF8F0),
    surfaceContainer = Color(0xFFF7F3E9),
    surfaceContainerHigh = Color(0xFFF0EBDF),
    surfaceContainerHighest = Color(0xFFE9E3D6),
    inverseSurface = Color(0xFF2D332F),
    inverseOnSurface = Color(0xFFF0EEE6),
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFFF6DAD7),
    onErrorContainer = Color(0xFF5A1712),
    outline = Color(0xFFC9C2B4),
    outlineVariant = Color(0xFFE2DCCF),
    scrim = Color.Black,
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD3C3),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF0F5247),
    onPrimaryContainer = Color(0xFFD6F4EC),
    inversePrimary = Teal,
    secondary = Color(0xFFE7B183),
    onSecondary = Color(0xFF4A2410),
    secondaryContainer = Color(0xFF63391D),
    onSecondaryContainer = Color(0xFFFFDCC2),
    tertiary = Color(0xFFA8C8E4),
    onTertiary = Color(0xFF0E2D42),
    tertiaryContainer = Color(0xFF23465F),
    onTertiaryContainer = Color(0xFFD3E6F7),
    // Dark uses a tonal ramp: background is the deepest step, cards sit on
    // surface, nested tiles sit on surfaceContainerHigh. No border is required.
    background = Color(0xFF111815),
    onBackground = Color(0xFFEDE8DD),
    surface = Color(0xFF1B2521),
    onSurface = Color(0xFFEDE8DD),
    surfaceVariant = Color(0xFF2A3832),
    onSurfaceVariant = Color(0xFFC3C7BC),
    surfaceTint = Color(0xFF8FD3C3),
    surfaceContainerLowest = Color(0xFF0D1310),
    surfaceContainerLow = Color(0xFF202B26),
    surfaceContainer = Color(0xFF25312C),
    surfaceContainerHigh = Color(0xFF2B3A34),
    surfaceContainerHighest = Color(0xFF33443D),
    inverseSurface = Color(0xFFEDE8DD),
    inverseOnSurface = Color(0xFF2D332F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF6F7E76),
    outlineVariant = Color(0xFF33423C),
    scrim = Color.Black,
)

val AdminFontFamily = FontFamily(
    Font(R.font.ibmplexsansarabic_regular, FontWeight.Normal),
    Font(R.font.ibmplexsansarabic_medium, FontWeight.Medium),
    Font(R.font.ibmplexsansarabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibmplexsansarabic_bold, FontWeight.Bold),
)

val AdminTypography = Typography(
    displayLarge = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 48.sp),
    displayMedium = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 42.sp),
    displaySmall = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 38.sp),
    headlineLarge = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 25.sp),
    titleSmall = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 27.sp),
    bodyMedium = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 23.sp),
    bodySmall = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 21.sp),
    labelMedium = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = AdminFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 17.sp),
)

val AdminShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val screenHorizontal = 20.dp
    val cardPadding = 18.dp
    val sectionGap = 24.dp
}

/** Semantic tones used for review states and decisions. */
enum class Tone { NEUTRAL, TEAL, AMBER, DANGER, CLAY }

@Composable
fun toneColor(tone: Tone): Color {
    val dark = isSystemInDarkTheme()
    return when (tone) {
        Tone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
        Tone.TEAL -> if (dark) Color(0xFF7ED9AB) else Color(0xFF1E7A4B)
        Tone.AMBER -> if (dark) Color(0xFFF0C27A) else Color(0xFF8A560D)
        Tone.DANGER -> if (dark) Color(0xFFF3A49C) else Color(0xFFB23A30)
        Tone.CLAY -> if (dark) Color(0xFFE7B183) else Clay
    }
}

@Composable
fun AdminTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AdminTypography,
        shapes = AdminShapes,
        content = content,
    )
}

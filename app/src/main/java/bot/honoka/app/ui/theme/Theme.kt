package bot.honoka.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HonokaDark = darkColorScheme(
    primary = Color(0xFFF0A3BE),
    onPrimary = Color(0xFF4E1328),
    primaryContainer = Color(0xFF7C3350),
    onPrimaryContainer = Color(0xFFFFD9E4),
    inversePrimary = Color(0xFF9B4564),
    secondary = Color(0xFFE7B8C8),
    onSecondary = Color(0xFF462631),
    secondaryContainer = Color(0xFF5F3A48),
    onSecondaryContainer = Color(0xFFFFD9E4),
    tertiary = Color(0xFFE8C49A),
    onTertiary = Color(0xFF432C0E),
    tertiaryContainer = Color(0xFF5C4324),
    onTertiaryContainer = Color(0xFFFFE6C7),
    background = Color(0xFF100D11),
    onBackground = Color(0xFFF4ECEF),
    surface = Color(0xFF100D11),
    onSurface = Color(0xFFF4ECEF),
    surfaceVariant = Color(0xFF3A2C33),
    onSurfaceVariant = Color(0xFFDCC6CE),
    surfaceTint = Color(0xFFF0A3BE),
    inverseSurface = Color(0xFFF4ECEF),
    inverseOnSurface = Color(0xFF34282E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFFA58B95),
    outlineVariant = Color(0xFF564148),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3D3238),
    surfaceDim = Color(0xFF100D11),
    surfaceContainerLowest = Color(0xFF0C0A0D),
    surfaceContainerLow = Color(0xFF1A1418),
    surfaceContainer = Color(0xFF221A1F),
    surfaceContainerHigh = Color(0xFF2C2228),
    surfaceContainerHighest = Color(0xFF382B32),
)

private val HonokaTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
)

private val HonokaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HonokaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HonokaDark,
        typography = HonokaTypography,
        shapes = HonokaShapes,
        content = content,
    )
}

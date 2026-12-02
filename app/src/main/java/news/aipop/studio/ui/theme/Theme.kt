package news.aipop.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val StudioLime = Color(0xFFC8FF62)
val StudioEmerald = Color(0xFF34D399)
val StudioTeal = Color(0xFF0F766E)
val StudioAmber = Color(0xFFFBBF24)
val StudioWarn = Color(0xFFFB7185)

private val DarkStudioScheme = darkColorScheme(
    primary = StudioLime,
    onPrimary = Color(0xFF10150A),
    primaryContainer = Color(0xFF232E17),
    onPrimaryContainer = StudioLime,
    secondary = StudioEmerald,
    onSecondary = Color(0xFF062117),
    secondaryContainer = Color(0xFF152922),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = StudioAmber,
    background = Color(0xFF0F130E),
    onBackground = Color(0xFFF2F4EC),
    surface = Color(0xFF171C15),
    onSurface = Color(0xFFF2F4EC),
    surfaceVariant = Color(0xFF1F261C),
    onSurfaceVariant = Color(0xFFA6B0A0),
    outline = Color(0xFF2E3829),
    error = StudioWarn
)

private val LightPaperScheme = lightColorScheme(
    primary = StudioTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF0D4A45),
    secondary = Color(0xFF4D7C0F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECFCCB),
    onSecondaryContainer = Color(0xFF365314),
    tertiary = Color(0xFFB45309),
    background = Color(0xFFFAF9F5),
    onBackground = Color(0xFF171A1C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171A1C),
    surfaceVariant = Color(0xFFF2F0E8),
    onSurfaceVariant = Color(0xFF576067),
    outline = Color(0xFFE2DFD5),
    error = Color(0xFFBE123C)
)

private val StudioTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun StudioTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkStudioScheme else LightPaperScheme,
        typography = StudioTypography,
        content = content
    )
}

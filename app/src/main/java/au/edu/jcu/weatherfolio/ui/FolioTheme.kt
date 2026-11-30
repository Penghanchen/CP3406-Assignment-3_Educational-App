package au.edu.jcu.weatherfolio.ui

import androidx.compose.foundation.isSystemInDarkTheme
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

private val Paper = lightColorScheme(
    primary = Color(0xFF245F70), onPrimary = Color.White,
    primaryContainer = Color(0xFFD1EBEF), onPrimaryContainer = Color(0xFF103D47),
    secondary = Color(0xFF78502D), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E3CC), onSecondaryContainer = Color(0xFF4C331F),
    tertiary = Color(0xFF37644D), tertiaryContainer = Color(0xFFDCECDD),
    onTertiaryContainer = Color(0xFF234532),
    background = Color(0xFFF8F6EF), onBackground = Color(0xFF1B3439),
    surface = Color(0xFFF8F6EF), onSurface = Color(0xFF1B3439),
    surfaceVariant = Color(0xFFEAEDE5), onSurfaceVariant = Color(0xFF4A5F60),
    surfaceContainerLowest = Color(0xFFFFFEF9), surfaceContainerLow = Color(0xFFF4F1E9),
    surfaceContainer = Color(0xFFEFECE3), surfaceContainerHigh = Color(0xFFE7E5DB),
    outline = Color(0xFF6C7A76), outlineVariant = Color(0xFFC8CDC2)
)

private val Night = darkColorScheme(
    primary = Color(0xFFA0D5DF), onPrimary = Color(0xFF103741),
    primaryContainer = Color(0xFF254951), onPrimaryContainer = Color(0xFFCAECF0),
    secondary = Color(0xFFE4BE91), secondaryContainer = Color(0xFF513F2E),
    onSecondaryContainer = Color(0xFFF6E3CC), tertiary = Color(0xFFA8CCB4),
    tertiaryContainer = Color(0xFF2E493D), onTertiaryContainer = Color(0xFFD0E9D8),
    background = Color(0xFF152327), onBackground = Color(0xFFE9EFEB),
    surface = Color(0xFF152327), onSurface = Color(0xFFE9EFEB),
    surfaceVariant = Color(0xFF2D3E3F), onSurfaceVariant = Color(0xFFBAC9C6),
    surfaceContainerLowest = Color(0xFF1B2D31), surfaceContainerLow = Color(0xFF1C2A2D),
    surfaceContainer = Color(0xFF243438), surfaceContainerHigh = Color(0xFF304246),
    outline = Color(0xFF8B9B99), outlineVariant = Color(0xFF435453)
)

private val FolioType = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 36.sp, lineHeight = 41.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 29.sp, lineHeight = 35.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 23.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.0.sp)
)

@Composable
fun WeatherFolioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Night else Paper,
        typography = FolioType,
        content = content
    )
}

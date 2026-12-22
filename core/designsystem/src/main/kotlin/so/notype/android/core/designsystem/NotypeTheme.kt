package so.notype.android.core.designsystem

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = NotypeColors.ForestGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE9E3),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = NotypeColors.DeepPlum,
    onSecondary = Color.White,
    secondaryContainer = NotypeColors.Blush,
    onSecondaryContainer = Color(0xFF340B27),
    tertiary = NotypeColors.WarmAmber,
    onTertiary = Color(0xFF291A00),
    background = NotypeColors.LightBackground,
    onBackground = NotypeColors.LightOnSurface,
    surface = NotypeColors.LightSurface,
    onSurface = NotypeColors.LightOnSurface,
    surfaceVariant = NotypeColors.LightSurfaceVariant,
    onSurfaceVariant = NotypeColors.LightOnSurfaceVariant,
    outline = NotypeColors.LightOutline,
)

private val DarkColors = darkColorScheme(
    primary = NotypeColors.MintAccent,
    onPrimary = Color(0xFF003730),
    primaryContainer = NotypeColors.ForestGreen,
    onPrimaryContainer = Color(0xFFD2F3EC),
    secondary = NotypeColors.SoftPlum,
    onSecondary = Color(0xFF451435),
    secondaryContainer = NotypeColors.DeepPlum,
    onSecondaryContainer = NotypeColors.Blush,
    tertiary = NotypeColors.WarmAmber,
    onTertiary = Color(0xFF3A2600),
    background = NotypeColors.DarkBackground,
    onBackground = NotypeColors.DarkOnSurface,
    surface = NotypeColors.DarkSurface,
    onSurface = NotypeColors.DarkOnSurface,
    surfaceVariant = NotypeColors.DarkSurfaceVariant,
    onSurfaceVariant = NotypeColors.DarkOnSurfaceVariant,
    outline = NotypeColors.DarkOutline,
)

/**
 * Uses [FontFamily.SansSerif] so Android resolves native system font fallbacks for
 * Devanagari (Hindi / Hinglish) and Gujarati scripts alongside Latin glyphs.
 */
private val NotypeTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

private val NotypeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun NotypeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = NotypeTypography,
        shapes = NotypeShapes,
        content = content,
    )
}

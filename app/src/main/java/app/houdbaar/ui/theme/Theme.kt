package app.houdbaar.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Light = lightColorScheme(
    primary = Color(0xFF00696B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF9CF1F2),
    onPrimaryContainer = Color(0xFF002020),
    secondary = Color(0xFF4A6363),
    secondaryContainer = Color(0xFFCCE8E7),
    tertiary = Color(0xFF8B5000),
    tertiaryContainer = Color(0xFFFFDCBE),
    background = Color(0xFFF7F8F6),
    surface = Color(0xFFF7F8F6),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEFF2F0),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF80D4D5),
    onPrimary = Color(0xFF003737),
    primaryContainer = Color(0xFF004F50),
    onPrimaryContainer = Color(0xFF9CF1F2),
    secondary = Color(0xFFB0CCCB),
    secondaryContainer = Color(0xFF324B4B),
    tertiary = Color(0xFFFFB871),
    tertiaryContainer = Color(0xFF6A3B00),
)

/** Colours for the expiry badges, which must stay recognisable with any (dynamic) theme. */
@Immutable
data class BadgeColors(
    val expiredBg: Color, val expiredFg: Color,
    val soonBg: Color, val soonFg: Color,
    val laterBg: Color, val laterFg: Color,
)

private val LightBadges = BadgeColors(
    Color(0xFFFFDAD6), Color(0xFF93000A),
    Color(0xFFFFE3C7), Color(0xFF7A3E00),
    Color(0xFFE6E9E7), Color(0xFF404846),
)
private val DarkBadges = BadgeColors(
    Color(0xFF93000A), Color(0xFFFFDAD6),
    Color(0xFF6A3B00), Color(0xFFFFDCBE),
    Color(0xFF3A4240), Color(0xFFDDE4E2),
)

val LocalBadgeColors = staticCompositionLocalOf { LightBadges }

@Composable
fun HoudbaarTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> Dark
        else -> Light
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalBadgeColors provides if (dark) DarkBadges else LightBadges) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

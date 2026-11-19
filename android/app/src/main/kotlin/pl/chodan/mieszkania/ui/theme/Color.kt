package pl.chodan.mieszkania.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// sRGB values of the mockups' oklch tokens (`.ku` = DESIGN.md light, `.ku.dark` = dark extension).
private val LightAccent = Color(0xFF346ECD)
private val LightAccentDeep = Color(0xFF1952AF)
private val LightAccentSoft = Color(0xFFE3EFFF)
private val LightOnAccent = Color(0xFFFFFFFF)
private val LightPaper = Color(0xFFFAF9F6)
private val LightSurface = Color(0xFFFFFFFF)
private val LightSunken = Color(0xFFF6F5F2)
private val LightHairline = Color(0xFFE9E8E3)
private val LightHairlineStrong = Color(0xFFDFDEDA)
private val LightInk = Color(0xFF171B20)
private val LightInkSecondary = Color(0xFF606369)
private val LightMuted = Color(0xFF6F7276)
private val LightDanger = Color(0xFFA5292B)
private val LightDangerSoft = Color(0xFFFFE5E1)
private val LightDisabledFill = Color(0xFFEFEEEB)
private val LightDisabledText = Color(0xFFA6A4A0)

private val DarkAccent = Color(0xFF7EABF6)
private val DarkAccentDeep = Color(0xFFA2C5FF)
private val DarkAccentSoft = Color(0xFF1D3256)
private val DarkOnAccent = Color(0xFF08152C)
private val DarkPaper = Color(0xFF0E1114)
private val DarkSurface = Color(0xFF171A1E)
private val DarkSunken = Color(0xFF131519)
private val DarkHairline = Color(0xFF26292E)
private val DarkHairlineStrong = Color(0xFF34383E)
private val DarkInk = Color(0xFFE9EBEF)
private val DarkInkSecondary = Color(0xFFADB1B8)
private val DarkMuted = Color(0xFF95989F)
private val DarkDanger = Color(0xFFFDA19A)
private val DarkDangerSoft = Color(0xFF47211E)
private val DarkDisabledFill = Color(0xFF222428)
private val DarkDisabledText = Color(0xFF6F7276)

// Secondary and tertiary repeat the accent so no baseline M3 purple leaks into components,
// and the surface containers stay on `surface` to keep cards and dialogs flat.
val LightColors = lightColorScheme(
    primary = LightAccent,
    onPrimary = LightOnAccent,
    primaryContainer = LightAccentSoft,
    onPrimaryContainer = LightAccentDeep,
    secondary = LightAccent,
    onSecondary = LightOnAccent,
    secondaryContainer = LightAccentSoft,
    onSecondaryContainer = LightAccentDeep,
    tertiary = LightAccent,
    onTertiary = LightOnAccent,
    tertiaryContainer = LightAccentSoft,
    onTertiaryContainer = LightAccentDeep,
    background = LightPaper,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSunken,
    onSurfaceVariant = LightInkSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSunken,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurface,
    surfaceContainerHighest = LightSurface,
    outline = LightHairlineStrong,
    outlineVariant = LightHairline,
    error = LightDanger,
    onError = LightSurface,
    errorContainer = LightDangerSoft,
    onErrorContainer = LightDanger,
)

val DarkColors = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkOnAccent,
    primaryContainer = DarkAccentSoft,
    onPrimaryContainer = DarkAccentDeep,
    secondary = DarkAccent,
    onSecondary = DarkOnAccent,
    secondaryContainer = DarkAccentSoft,
    onSecondaryContainer = DarkAccentDeep,
    tertiary = DarkAccent,
    onTertiary = DarkOnAccent,
    tertiaryContainer = DarkAccentSoft,
    onTertiaryContainer = DarkAccentDeep,
    background = DarkPaper,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSunken,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkSunken,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurface,
    surfaceContainerHighest = DarkSurface,
    outline = DarkHairlineStrong,
    outlineVariant = DarkHairline,
    error = DarkDanger,
    onError = DarkSurface,
    errorContainer = DarkDangerSoft,
    onErrorContainer = DarkDanger,
)

@Immutable
data class ExtraColors(
    val muted: Color,
    val disabledFill: Color,
    val disabledText: Color,
)

val LightExtraColors = ExtraColors(
    muted = LightMuted,
    disabledFill = LightDisabledFill,
    disabledText = LightDisabledText,
)

val DarkExtraColors = ExtraColors(
    muted = DarkMuted,
    disabledFill = DarkDisabledFill,
    disabledText = DarkDisabledText,
)

val LocalExtraColors = staticCompositionLocalOf { LightExtraColors }

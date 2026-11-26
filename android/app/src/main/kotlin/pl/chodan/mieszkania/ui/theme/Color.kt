package pl.chodan.mieszkania.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// sRGB values of the DESIGN.md oklch tokens.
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
private val LightPaid = Color(0xFF006925)
private val LightPaidSoft = Color(0xFFDCF7E1)
private val LightPending = Color(0xFF844200)
private val LightPendingSoft = Color(0xFFFFEFCD)
private val LightEnded = Color(0xFF781827)
private val LightEndedSoft = Color(0xFFF8E2E2)
private val LightNeutralSoft = Color(0xFFF0EEEA)
private val LightOnInkMuted = Color(0xFFAAAEB4)
private val LightOnInkSuccess = Color(0xFF62BB78)
private val LightOnInkWarning = Color(0xFFEBB25F)
private val LightOnInkDanger = Color(0xFFF7857D)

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

@Immutable
data class ExtraColors(
    val muted: Color,
    val disabledFill: Color,
    val disabledText: Color,
    val paid: Color,
    val paidSoft: Color,
    val pending: Color,
    val pendingSoft: Color,
    val overdue: Color,
    val overdueSoft: Color,
    val ended: Color,
    val endedSoft: Color,
    val neutralSoft: Color,
    val ink: Color,
    val onInkMuted: Color,
    val onInkSuccess: Color,
    val onInkWarning: Color,
    val onInkDanger: Color,
)

val LightExtraColors = ExtraColors(
    muted = LightMuted,
    disabledFill = LightDisabledFill,
    disabledText = LightDisabledText,
    paid = LightPaid,
    paidSoft = LightPaidSoft,
    pending = LightPending,
    pendingSoft = LightPendingSoft,
    overdue = LightDanger,
    overdueSoft = LightDangerSoft,
    ended = LightEnded,
    endedSoft = LightEndedSoft,
    neutralSoft = LightNeutralSoft,
    ink = LightInk,
    onInkMuted = LightOnInkMuted,
    onInkSuccess = LightOnInkSuccess,
    onInkWarning = LightOnInkWarning,
    onInkDanger = LightOnInkDanger,
)

val LocalExtraColors = staticCompositionLocalOf { LightExtraColors }

package pl.chodan.mieszkania.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import pl.chodan.mieszkania.R

private val Sora = FontFamily(
    Font(R.font.sora_semibold, FontWeight.SemiBold),
    Font(R.font.sora_bold, FontWeight.Bold),
)

private val PublicSans = FontFamily(
    Font(R.font.public_sans_regular, FontWeight.Normal),
    Font(R.font.public_sans_medium, FontWeight.Medium),
    Font(R.font.public_sans_semibold, FontWeight.SemiBold),
)

private fun sora(weight: FontWeight, size: Float, lineHeight: Float, letterSpacing: Float = 0f) = TextStyle(
    fontFamily = Sora,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.em,
)

private fun publicSans(weight: FontWeight, size: Float, lineHeight: Float, letterSpacing: Float = 0f) = TextStyle(
    fontFamily = PublicSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.em,
)

// Sizes follow DESIGN.md and the mockups: display = page/login titles and stats,
// headline = dialog title, title = card names and counts, body/label = Public Sans text.
// Slots no screen names directly stay set because Material 3 components read them as their defaults.
val MieszkaniaTypography = Typography(
    displayLarge = sora(FontWeight.Bold, 32f, 38f, -0.01f),
    displayMedium = sora(FontWeight.Bold, 28f, 32f, -0.01f),
    displaySmall = sora(FontWeight.Bold, 26f, 31f, -0.01f),
    headlineLarge = sora(FontWeight.Bold, 24f, 30f),
    headlineMedium = sora(FontWeight.Bold, 22f, 28f),
    headlineSmall = sora(FontWeight.Bold, 20f, 25f),
    titleLarge = sora(FontWeight.Bold, 18f, 22f, -0.01f),
    titleMedium = sora(FontWeight.SemiBold, 16f, 21f),
    titleSmall = sora(FontWeight.SemiBold, 15f, 20f),
    bodyLarge = publicSans(FontWeight.Normal, 14.5f, 22f),
    bodyMedium = publicSans(FontWeight.Normal, 14f, 21f),
    bodySmall = publicSans(FontWeight.Normal, 13.5f, 20f),
    labelLarge = publicSans(FontWeight.SemiBold, 13.5f, 18f),
    labelMedium = publicSans(FontWeight.Medium, 12.5f, 18f),
    labelSmall = publicSans(FontWeight.SemiBold, 11.5f, 14f, 0.03f),
)

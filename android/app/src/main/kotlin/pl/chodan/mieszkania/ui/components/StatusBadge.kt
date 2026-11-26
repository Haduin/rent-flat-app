package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

enum class BadgeTone { Success, Warning, Danger, Ended, Neutral, Accent, Contrast }

@Composable
fun StatusBadge(text: String, tone: BadgeTone, modifier: Modifier = Modifier) {
    val (container, content) = badgeColors(tone)
    Surface(color = container, contentColor = content, shape = CircleShape, modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, letterSpacing = 0.sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun badgeColors(tone: BadgeTone): Pair<Color, Color> {
    val colors = MaterialTheme.colorScheme
    val extra = LocalExtraColors.current
    return when (tone) {
        BadgeTone.Success -> extra.paidSoft to extra.paid
        BadgeTone.Warning -> extra.pendingSoft to extra.pending
        BadgeTone.Danger -> extra.overdueSoft to extra.overdue
        BadgeTone.Ended -> extra.endedSoft to extra.ended
        BadgeTone.Neutral -> extra.neutralSoft to colors.onSurfaceVariant
        BadgeTone.Accent -> colors.primaryContainer to colors.onPrimaryContainer
        BadgeTone.Contrast -> extra.ink to colors.onPrimary
    }
}

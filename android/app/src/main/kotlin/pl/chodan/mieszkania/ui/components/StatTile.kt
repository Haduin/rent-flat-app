package pl.chodan.mieszkania.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

/**
 * One KPI as a phone ledger line: label and caption at the start, the figure at the end. The [dark] tile is the
 * headline figure (ink background). With [onClick] the whole line is one button leading to the list behind the figure.
 */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    captionTone: BadgeTone = BadgeTone.Neutral,
    @DrawableRes icon: Int? = null,
    dark: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val extra = LocalExtraColors.current
    val container = if (dark) extra.ink else colors.surface
    val border = if (dark) null else BorderStroke(1.dp, colors.outlineVariant)
    val tileModifier = modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
    val body: @Composable () -> Unit = {
        StatTileBody(label = label, value = value, caption = caption, captionTone = captionTone, icon = icon, dark = dark)
    }
    if (null == onClick) {
        Surface(color = container, shape = MaterialTheme.shapes.medium, border = border, modifier = tileModifier, content = body)
    } else {
        Surface(onClick = onClick, color = container, shape = MaterialTheme.shapes.medium, border = border, modifier = tileModifier, content = body)
    }
}

@Composable
private fun StatTileBody(label: String, value: String, caption: String?, captionTone: BadgeTone, icon: Int?, dark: Boolean) {
    val colors = MaterialTheme.colorScheme
    val extra = LocalExtraColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(16.dp),
    ) {
        if (null != icon && !dark) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .background(colors.primaryContainer, MaterialTheme.shapes.small),
            ) {
                Icon(painter = painterResource(icon), contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                fontWeight = FontWeight.Medium,
                color = if (dark) extra.onInkMuted else colors.onSurfaceVariant,
            )
            if (null != caption) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = captionColor(captionTone, dark),
                )
            }
        }
        Text(
            text = value,
            style = if (dark) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
            color = if (dark) colors.onPrimary else colors.onSurface,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun captionColor(tone: BadgeTone, dark: Boolean): Color {
    val extra = LocalExtraColors.current
    return when (tone) {
        BadgeTone.Success -> if (dark) extra.onInkSuccess else extra.paid
        BadgeTone.Warning -> if (dark) extra.onInkWarning else extra.pending
        BadgeTone.Danger -> if (dark) extra.onInkDanger else extra.overdue
        BadgeTone.Ended, BadgeTone.Neutral, BadgeTone.Accent, BadgeTone.Contrast ->
            if (dark) extra.onInkMuted else MaterialTheme.colorScheme.onSurfaceVariant
    }
}

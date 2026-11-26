package pl.chodan.mieszkania.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

enum class RowActionVariant { Primary, Secondary, DangerOutline, Ghost }

private val MIN_TARGET = 44.dp

/**
 * A text row action ("Potwierdź", "Edytuj"), optionally with a leading icon. While [inProgress] it is disabled
 * and shows a spinner in place of the icon, so a second tap is ignored.
 */
@Composable
fun RowActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: RowActionVariant = RowActionVariant.Secondary,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    inProgress: Boolean = false,
) {
    RowActionSurface(
        onClick = onClick,
        variant = variant,
        enabled = enabled && !inProgress,
        contentPadding = PaddingValues(horizontal = 14.dp),
        modifier = modifier,
    ) {
        if (inProgress) {
            CircularProgressIndicator(strokeWidth = 2.dp, color = LocalContentColor.current, modifier = Modifier.size(16.dp))
        } else if (null != icon) {
            Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = if (inProgress || null != icon) Modifier.padding(start = 8.dp) else Modifier,
        )
    }
}

/** An icon-only row action; [contentDescription] is what a screen reader announces ("Edytuj", "Usuń"). */
@Composable
fun RowActionIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: RowActionVariant = RowActionVariant.Secondary,
    enabled: Boolean = true,
) {
    RowActionSurface(
        onClick = onClick,
        variant = variant,
        enabled = enabled,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier,
    ) {
        Icon(painter = painterResource(icon), contentDescription = contentDescription, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun RowActionSurface(
    onClick: () -> Unit,
    variant: RowActionVariant,
    enabled: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        colors = rowActionColors(variant),
        border = rowActionBorder(variant, enabled),
        contentPadding = contentPadding,
        modifier = modifier.defaultMinSize(minWidth = MIN_TARGET, minHeight = MIN_TARGET),
        content = content,
    )
}

@Composable
private fun rowActionColors(variant: RowActionVariant): ButtonColors {
    val colors = MaterialTheme.colorScheme
    val extra = LocalExtraColors.current
    val (container, content) = when (variant) {
        RowActionVariant.Primary -> colors.primary to colors.onPrimary
        RowActionVariant.Secondary -> colors.surface to colors.onSurface
        RowActionVariant.DangerOutline -> colors.surface to colors.error
        RowActionVariant.Ghost -> Color.Transparent to colors.onSurfaceVariant
    }
    return ButtonDefaults.buttonColors(
        containerColor = container,
        contentColor = content,
        disabledContainerColor = if (RowActionVariant.Ghost == variant) Color.Transparent else extra.disabledFill,
        disabledContentColor = extra.disabledText,
    )
}

@Composable
private fun rowActionBorder(variant: RowActionVariant, enabled: Boolean): BorderStroke? {
    val colors = MaterialTheme.colorScheme
    return when (variant) {
        RowActionVariant.Primary, RowActionVariant.Ghost -> null
        RowActionVariant.Secondary -> BorderStroke(1.dp, colors.outline)
        RowActionVariant.DangerOutline -> BorderStroke(1.dp, if (enabled) colors.error else colors.outline)
    }
}

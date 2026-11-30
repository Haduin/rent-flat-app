package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val CORNER = 12.dp

/**
 * The flat white card: 12dp radius, 1dp hairline, no shadow. [dashed] is the placeholder look of an empty slot
 * (a free room).
 */
@Composable
fun FlatCard(
    modifier: Modifier = Modifier,
    dashed: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surface,
        contentColor = colors.onSurface,
        shape = MaterialTheme.shapes.medium,
        border = if (dashed) null else BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .then(if (dashed) Modifier.dashedBorder(colors.outline) else Modifier),
    ) {
        Box(modifier = Modifier.padding(16.dp)) { content() }
    }
}

// Compose borders have no dash style, so the dashed outline is drawn over the card.
private fun Modifier.dashedBorder(color: Color): Modifier = drawWithContent {
    drawContent()
    val strokeWidth = 1.dp.toPx()
    val inset = strokeWidth / 2
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokeWidth, size.height - strokeWidth),
        cornerRadius = CornerRadius(CORNER.toPx() - inset),
        style = Stroke(width = strokeWidth, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
    )
}

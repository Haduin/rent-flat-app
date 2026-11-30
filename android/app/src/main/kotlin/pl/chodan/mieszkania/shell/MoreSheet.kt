package pl.chodan.mieszkania.shell

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.R

private class MoreRow(val section: ShellKey, @StringRes val label: Int, @DrawableRes val icon: Int)

private val MORE_ROWS = listOf(
    MoreRow(ApartmentsRoot, R.string.shell_section_apartments, R.drawable.ic_building),
    MoreRow(TemplatesRoot, R.string.shell_section_templates, R.drawable.ic_calendar),
    MoreRow(PersonsRoot, R.string.shell_section_persons, R.drawable.ic_users),
)

/**
 * The Więcej sheet: the rarer sections, the [activeSection] tinted, then "Wyloguj się" under a hairline.
 * The sheet animates away before [onOpenSection] or [onLogout] runs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreSheet(
    activeSection: ShellKey?,
    onOpenSection: (ShellKey) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val closeThen: (() -> Unit) -> Unit = { action ->
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            Text(
                text = stringResource(R.string.shell_more_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .padding(start = 4.dp, bottom = 10.dp)
                    .semantics { heading() },
            )
            MORE_ROWS.forEach { row ->
                SheetRow(
                    label = stringResource(row.label),
                    icon = row.icon,
                    isActive = row.section == activeSection,
                    onClick = { closeThen { onOpenSection(row.section) } },
                )
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(top = 8.dp))
            SheetRow(
                label = stringResource(R.string.shell_logout),
                icon = R.drawable.ic_logout,
                isActive = false,
                onClick = { closeThen(onLogout) },
            )
        }
    }
}

@Composable
private fun SheetRow(label: String, @DrawableRes icon: Int, isActive: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (isActive) colors.onPrimaryContainer else colors.onSurface
    val shape = MaterialTheme.shapes.small
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (isActive) colors.primaryContainer else Color.Transparent, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (isActive) Modifier.semantics { selected = true } else Modifier)
            .padding(horizontal = 16.dp),
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
        )
    }
}

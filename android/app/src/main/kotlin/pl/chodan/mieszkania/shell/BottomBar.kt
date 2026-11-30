package pl.chodan.mieszkania.shell

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.theme.CONTENT_MAX_WIDTH

private class BottomTab(val tab: Tab, @StringRes val label: Int, @DrawableRes val icon: Int)

private val BOTTOM_TABS = listOf(
    BottomTab(Tab.Dashboard, R.string.shell_tab_dashboard, R.drawable.ic_grid),
    BottomTab(Tab.Payments, R.string.shell_tab_payments, R.drawable.ic_trending_up),
    BottomTab(Tab.Expenses, R.string.shell_tab_expenses, R.drawable.ic_wallet),
    BottomTab(Tab.Contracts, R.string.shell_tab_contracts, R.drawable.ic_file_text),
    BottomTab(Tab.More, R.string.shell_tab_more, R.drawable.ic_more),
)

/**
 * Five equal 52dp tabs; the active one is tinted across its whole width and height as on web, with no M3 pill.
 * Więcej only opens the sheet through [onOpenMore]: the tab becomes active once a section is chosen there.
 */
@Composable
fun BottomBar(selectedTab: Tab, onSelectTab: (Tab) -> Unit, onOpenMore: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surface, contentColor = colors.onSurface, modifier = modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
            Row(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .fillMaxWidth()
                    .selectableGroup(),
            ) {
                BOTTOM_TABS.forEach { item ->
                    BottomTabItem(
                        item = item,
                        isSelected = item.tab == selectedTab,
                        onClick = { if (Tab.More == item.tab) onOpenMore() else onSelectTab(item.tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomTabItem(item: BottomTab, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 52.dp)
            .background(if (isSelected) colors.primaryContainer else Color.Transparent)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painter = painterResource(item.icon), contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            Text(
                text = stringResource(item.label),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, lineHeight = 14.sp),
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

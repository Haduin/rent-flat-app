package pl.chodan.mieszkania.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.LogoTile
import pl.chodan.mieszkania.ui.components.MonthChip
import pl.chodan.mieszkania.ui.components.MonthPickerDialog
import pl.chodan.mieszkania.ui.theme.CONTENT_MAX_WIDTH

/** Only these screens filter by the shell month; elsewhere the chip is hidden, as on web. */
private val MONTH_SCOPED_KEYS: Set<ShellKey> = setOf(DashboardRoot, PaymentsRoot, ExpensesRoot)

/** The 60dp header: the logo on tab roots, "Wstecz" on pushed screens, the month chip on month-scoped screens. */
@Composable
fun ShellTopBar(
    visibleKey: ShellKey,
    isPushed: Boolean,
    month: YearMonth,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onPickMonth: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var isMonthPickerVisible by rememberSaveable { mutableStateOf(false) }
    Surface(color = colors.surface, contentColor = colors.onSurface, modifier = modifier.fillMaxWidth()) {
        Column {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .fillMaxWidth()
                    .height(60.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .widthIn(max = CONTENT_MAX_WIDTH)
                        .fillMaxWidth()
                        .padding(start = if (isPushed) 4.dp else 14.dp, end = 10.dp),
                ) {
                    if (isPushed) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_left),
                                contentDescription = stringResource(R.string.shell_back),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        LogoTile(size = 30.dp)
                    }
                    Spacer(Modifier.weight(1f))
                    if (visibleKey in MONTH_SCOPED_KEYS) {
                        MonthChip(
                            month = month,
                            onPrevious = onPreviousMonth,
                            onNext = onNextMonth,
                            onOpenPicker = { isMonthPickerVisible = true },
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
        }
    }

    if (isMonthPickerVisible) {
        MonthPickerDialog(
            selected = month,
            onPick = {
                isMonthPickerVisible = false
                onPickMonth(it)
            },
            onDismiss = { isMonthPickerVisible = false },
        )
    }
}

package pl.chodan.mieszkania.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.chodan.mieszkania.R

enum class LoginBannerVariant(@param:DrawableRes val icon: Int, val isError: Boolean) {
    Error(R.drawable.ic_banner_error, isError = true),
    SessionExpired(R.drawable.ic_banner_clock, isError = false),
}

@Composable
fun LoginBanner(
    variant: LoginBannerVariant,
    title: String,
    modifier: Modifier = Modifier,
    secondLine: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (variant.isError) colors.errorContainer else colors.primaryContainer,
        contentColor = if (variant.isError) colors.onErrorContainer else colors.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                liveRegion = if (variant.isError) LiveRegionMode.Assertive else LiveRegionMode.Polite
            },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(
                painter = painterResource(variant.icon),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(text = title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                if (null != secondLine) {
                    Text(text = secondLine, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

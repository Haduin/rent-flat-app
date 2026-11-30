package pl.chodan.mieszkania.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun MieszkaniaTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalExtraColors provides LightExtraColors) {
        MaterialTheme(
            colorScheme = LightColors,
            typography = MieszkaniaTypography,
            shapes = MieszkaniaShapes,
            content = content,
        )
    }
}

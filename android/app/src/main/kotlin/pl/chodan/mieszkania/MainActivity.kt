package pl.chodan.mieszkania

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.navigation.AppNavigation
import pl.chodan.mieszkania.ui.theme.MieszkaniaTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light styles keep the bar icons dark even in system dark mode, because the app is light only.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(NAVIGATION_BAR_SCRIM, NAVIGATION_BAR_DARK_SCRIM),
        )
        setContent {
            MieszkaniaTheme {
                AppNavigation(authRepository = authRepository)
            }
        }
    }
}

// The activity library's default scrims; the dark one is used where the system can't draw dark navigation icons (API 26).
private val NAVIGATION_BAR_SCRIM = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
private val NAVIGATION_BAR_DARK_SCRIM = Color.argb(0x80, 0x1B, 0x1B, 0x1B)

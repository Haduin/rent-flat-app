package pl.chodan.mieszkania

import android.content.Intent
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
import pl.chodan.mieszkania.push.EXTRA_MONTH
import pl.chodan.mieszkania.push.EXTRA_OPEN_PAYMENTS
import pl.chodan.mieszkania.push.PendingDeepLinks
import pl.chodan.mieszkania.push.PushRegistrar
import pl.chodan.mieszkania.push.parseMonth
import pl.chodan.mieszkania.ui.theme.MieszkaniaTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var pendingDeepLinks: PendingDeepLinks

    @Inject
    lateinit var pushRegistrar: PushRegistrar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated activity still carries the intent whose link was already taken.
        if (null == savedInstanceState) postDeepLink(intent)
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

    override fun onStart() {
        super.onStart()
        pushRegistrar.onForeground()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        postDeepLink(intent)
    }

    private fun postDeepLink(intent: Intent) {
        // Reopening the task from Recents replays the intent that started it, which is not a new tap.
        if (0 != intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) return
        if (!intent.getBooleanExtra(EXTRA_OPEN_PAYMENTS, false)) return
        intent.getStringExtra(EXTRA_MONTH)?.let(::parseMonth)?.let(pendingDeepLinks::openPayments)
    }
}

// The activity library's default scrims; the dark one is used where the system can't draw dark navigation icons (API 26).
private val NAVIGATION_BAR_SCRIM = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
private val NAVIGATION_BAR_DARK_SCRIM = Color.argb(0x80, 0x1B, 0x1B, 0x1B)

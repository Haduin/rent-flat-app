package pl.chodan.mieszkania

import android.os.Bundle
import androidx.activity.ComponentActivity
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
        enableEdgeToEdge()
        setContent {
            MieszkaniaTheme {
                AppNavigation(authRepository = authRepository)
            }
        }
    }
}

package id.sigapri

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.navigation.FlavorNavigation
import id.sigapri.navigation.SigapNavHost
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var flavor: FlavorNavigation

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { SigapTheme { SigapNavHost(flavor) } }
    }
}

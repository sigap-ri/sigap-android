package id.sigapri

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.navigation.FlavorNavigation
import id.sigapri.navigation.SigapNavHost
import id.sigapri.platform.LocalPhotoUrls
import id.sigapri.platform.PhotoUrls
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var flavor: FlavorNavigation
    @Inject lateinit var photoUrls: PhotoUrls

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalPhotoUrls provides photoUrls) {
                SigapTheme { SigapNavHost(flavor) }
            }
        }
    }
}

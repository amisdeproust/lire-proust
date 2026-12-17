package fr.samp.proustreader

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import fr.samp.proustreader.ui.ProustApp
import fr.samp.proustreader.ui.theme.ProustTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(PARCHMENT, PARCHMENT),
            navigationBarStyle = SystemBarStyle.light(PARCHMENT, PARCHMENT),
        )
        setContent {
            ProustTheme {
                ProustApp(onChromeVisibilityChanged = ::setSystemBarsVisible)
            }
        }
    }

    private fun setSystemBarsVisible(visible: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private companion object {
        val PARCHMENT = Color.rgb(244, 239, 229)
    }
}

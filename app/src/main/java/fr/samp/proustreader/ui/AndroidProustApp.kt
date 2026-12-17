package fr.samp.proustreader.ui

import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import fr.samp.proustreader.BuildConfig
import fr.samp.proustreader.data.BookmarkStore
import fr.samp.proustreader.data.CorpusRepository
import fr.samp.proustreader.data.NewsNetwork
import fr.samp.proustreader.data.NewsRepository
import fr.samp.proustreader.data.ReaderPreferences
import fr.samp.proustreader.data.SharedPreferencesNewsStateStore

/**
 * Point d'entrée Android de l'interface partagée (ADR 0009) : fournit la base SQLite, les
 * préférences, les signets, les actualités et les barres système d'Android, puis affiche le
 * lecteur commun à Android et iOS.
 */
@Composable
fun ProustApp(
    autoHideChrome: Boolean = true,
    onChromeVisibilityChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val platform = remember(context) { androidPlatform(context) }
    CompositionLocalProvider(LocalLireProustPlatform provides platform) {
        ProustReaderApp(
            autoHideChrome = autoHideChrome,
            onChromeVisibilityChanged = onChromeVisibilityChanged,
        )
    }
}

private fun androidPlatform(context: Context): LireProustPlatform {
    val application = context.applicationContext
    val activity = context.findComponentActivity()
    return LireProustPlatform(
        corpus = CorpusRepository(application),
        settings = ReaderPreferences(application),
        bookmarks = BookmarkStore(application),
        news = NewsRepository(SharedPreferencesNewsStateStore(application), NewsNetwork.fetcher()),
        versionName = BuildConfig.VERSION_NAME,
        log = { level, tag, message, error ->
            when (level) {
                LogLevel.Warning -> Log.w(tag, message, error)
                LogLevel.Error -> Log.e(tag, message, error)
            }
        },
        onSystemBarsChanged = { dark, paper ->
            val style = if (dark) SystemBarStyle.dark(paper) else SystemBarStyle.light(paper, paper)
            activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        },
    )
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

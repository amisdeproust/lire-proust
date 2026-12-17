package fr.samp.proustreader

import androidx.compose.ui.window.ComposeUIViewController
import fr.samp.proustreader.data.IosCorpusDatabase
import fr.samp.proustreader.data.IosNewsFetcher
import fr.samp.proustreader.data.KeyValueBookmarkStore
import fr.samp.proustreader.data.KeyValueNewsStateStore
import fr.samp.proustreader.data.KeyValueReaderSettings
import fr.samp.proustreader.data.NewsRepository
import fr.samp.proustreader.data.SqlCorpusRepository
import fr.samp.proustreader.data.UserDefaultsStore
import fr.samp.proustreader.ui.LireProustPlatform
import fr.samp.proustreader.ui.LocalLireProustPlatform
import fr.samp.proustreader.ui.LogLevel
import fr.samp.proustreader.ui.ProustReaderApp
import fr.samp.proustreader.ui.theme.ProustTheme
import androidx.compose.runtime.CompositionLocalProvider
import platform.Foundation.NSBundle
import platform.Foundation.NSLog
import platform.UIKit.UIViewController

/** Adresse du fichier des actualités de la SAMP (ADR 0008), la même que sur Android. */
const val NEWS_FEED_URL = "https://www.amisdeproust.fr/api/lire-proust/actualites.json"

/** Point d'entrée de l'application iOS : appelé par `ContentView.swift`. */
@Suppress("FunctionName", "unused")
fun MainViewController(): UIViewController {
    val platform = iosPlatform()
    return ComposeUIViewController {
        CompositionLocalProvider(LocalLireProustPlatform provides platform) {
            ProustTheme {
                ProustReaderApp()
            }
        }
    }
}

private fun iosPlatform(): LireProustPlatform {
    val version = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "?"
    return LireProustPlatform(
        corpus = SqlCorpusRepository(IosCorpusDatabase()),
        settings = KeyValueReaderSettings(UserDefaultsStore(KeyValueReaderSettings.STORE_NAME)),
        bookmarks = KeyValueBookmarkStore(UserDefaultsStore(KeyValueBookmarkStore.STORE_NAME)),
        news = NewsRepository(
            KeyValueNewsStateStore(UserDefaultsStore(KeyValueNewsStateStore.STORE_NAME)),
            IosNewsFetcher(NEWS_FEED_URL, userAgent = "LireProust/$version (iOS)"),
        ),
        versionName = version,
        log = { level, tag, message, error ->
            val prefix = if (level == LogLevel.Error) "Erreur" else "Avertissement"
            NSLog("%@", "$prefix [$tag] $message${error?.let { " : $it" }.orEmpty()}")
        },
    )
}

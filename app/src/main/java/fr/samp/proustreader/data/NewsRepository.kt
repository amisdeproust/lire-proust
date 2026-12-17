package fr.samp.proustreader.data

import android.content.Context
import androidx.annotation.VisibleForTesting
import fr.samp.proustreader.BuildConfig
import java.net.URL

/** État des actualités sur Android : fichier `reader_news` des SharedPreferences, exclu de la sauvegarde. */
class SharedPreferencesNewsStateStore(context: Context) :
    NewsStateStore by KeyValueNewsStateStore(SharedPreferencesStore(context, PREFERENCES_NAME)) {
    companion object {
        const val PREFERENCES_NAME = KeyValueNewsStateStore.STORE_NAME
    }
}

/** Source réseau des actualités, remplaçable par les tests instrumentés. */
object NewsNetwork {
    @VisibleForTesting
    @Volatile
    var fetcherOverride: NewsFetcher? = null

    fun fetcher(): NewsFetcher = fetcherOverride ?: HttpNewsFetcher(
        url = URL(BuildConfig.NEWS_FEED_URL),
        userAgent = "LireProust/${BuildConfig.VERSION_NAME} (Android)",
    )
}

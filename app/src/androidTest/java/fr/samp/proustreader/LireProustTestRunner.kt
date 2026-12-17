package fr.samp.proustreader

import android.os.Bundle
import androidx.test.runner.AndroidJUnitRunner
import fr.samp.proustreader.data.NewsFetchResult
import fr.samp.proustreader.data.NewsFetcher
import fr.samp.proustreader.data.NewsNetwork

/**
 * Lanceur des tests instrumentés. Aucun test ne doit dépendre du site de la SAMP : la lecture
 * réseau des actualités est remplacée par un échec immédiat. Les tests des actualités
 * installent leur propre faux fichier (NewsInstrumentedTest).
 */
class LireProustTestRunner : AndroidJUnitRunner() {
    override fun onCreate(arguments: Bundle?) {
        NewsNetwork.fetcherOverride = OFFLINE
        super.onCreate(arguments)
    }

    companion object {
        val OFFLINE = NewsFetcher { _, _ -> NewsFetchResult.Failed("réseau coupé pendant les tests") }
    }
}

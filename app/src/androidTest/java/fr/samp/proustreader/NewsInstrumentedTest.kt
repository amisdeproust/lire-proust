package fr.samp.proustreader

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import fr.samp.proustreader.data.NewsFetchResult
import fr.samp.proustreader.data.NewsFetcher
import fr.samp.proustreader.data.NewsNetwork
import fr.samp.proustreader.data.SharedPreferencesNewsStateStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * Actualités de la SAMP (ADR 0008), avec un faux fichier à la place du site : bandeau pour
 * l'actualité importante, écran des actualités, mémoire de ce qui a été vu, une seule requête
 * malgré la recréation de l'activité.
 */
class NewsInstrumentedTest {
    @get:Rule(order = 0)
    val composeRule = createEmptyComposeRule()

    @get:Rule(order = 1)
    val failureCapture = FailureCapture {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
            .joinToString("\n\n") { it.printTree() }
    }

    private val calls = AtomicInteger()
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun installFakeFeed() {
        targetContext().getSharedPreferences(SharedPreferencesNewsStateStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        NewsNetwork.fetcherOverride = NewsFetcher { _, _ ->
            calls.incrementAndGet()
            NewsFetchResult.Updated(FEED, "\"essai\"", null)
        }
    }

    @After
    fun restoreOffline() {
        scenario?.close()
        NewsNetwork.fetcherOverride = LireProustTestRunner.OFFLINE
        targetContext().getSharedPreferences(SharedPreferencesNewsStateStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun importantNewsIsAnnouncedReadAndRemembered() {
        scenario = ActivityScenario.launch(MainActivity::class.java)

        waitForTag("news_banner")
        composeRule.onNodeWithTag("news_banner")
            .assert(hasAnyDescendant(hasText("Assemblée générale de la SAMP", substring = true)))
        composeRule.onNodeWithTag("news_banner_open").performClick()

        waitForTag("news_screen")
        composeRule.onNodeWithTag("news_item_essai-important")
            .assert(hasAnyDescendant(hasText("Nouveau", substring = true)))
        composeRule.onNodeWithTag("news_item_essai-normal")
            .assert(hasAnyDescendant(hasText("Parution du Bulletin", substring = true)))
        composeRule.onNodeWithTag("news_link_essai-important").assertExists()
        // Le lien vers un autre site est écarté : pas de bouton « Lire la suite ».
        composeRule.onNodeWithTag("news_link_essai-normal").assertDoesNotExist()
        composeRule.onNodeWithTag("news_close").performClick()

        waitForTag("page_text")
        composeRule.onNodeWithTag("news_banner").assertDoesNotExist()

        // Recréation complète : rien n'est redemandé au site, rien n'est annoncé de nouveau.
        scenario!!.recreate()
        waitForTag("page_text")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_banner").assertDoesNotExist()
        assertEquals("Une seule requête malgré la recréation de l'activité.", 1, calls.get())

        if (composeRule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.TestTag, "navigation_open")).fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag("page_text").performClick()
        }
        waitForTag("navigation_open")
        composeRule.onNodeWithTag("navigation_open").performClick()
        waitForTag("navigation_news")
        composeRule.onNodeWithTag("navigation_news_count", useUnmergedTree = true).assertTextEquals("À jour")
        composeRule.onNodeWithTag("navigation_news").performClick()
        waitForTag("news_screen")
        composeRule.onNodeWithTag("news_close").performClick()
        waitForTag("navigation_news")
    }

    @Test
    fun closingTheBannerMarksTheNewsAsSeen() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForTag("news_banner")
        composeRule.onNodeWithTag("news_banner_close").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_banner").assertDoesNotExist()

        scenario!!.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForTag("page_text")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_banner").assertDoesNotExist()
    }

    private fun targetContext(): Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.TestTag, tag))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        val FEED = """
            {"schema_version":1,"generated_at":"2026-12-02T16:00:00Z","items":[
              {"id":"essai-important","published_at":"2026-12-02T09:00:00Z","expires_at":null,
               "importance":"important","title":"Assemblée générale de la SAMP",
               "summary":"Rendez-vous à Illiers-Combray.","url":"https://www.amisdeproust.fr/actualites"},
              {"id":"essai-normal","published_at":"2026-11-20T09:00:00Z","expires_at":null,
               "importance":"normal","title":"Parution du Bulletin Marcel Proust",
               "summary":"Le nouveau numéro est disponible.","url":"https://exemple.com/ailleurs"}
            ]}
        """.trimIndent()
    }
}

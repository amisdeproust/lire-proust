package fr.samp.proustreader.ui

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import fr.samp.proustreader.FailureCapture
import fr.samp.proustreader.printTree
import fr.samp.proustreader.saveCapture
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Captures du guide des testeurs (« Lire Proust — guide de test ») : les écrans que le
 * parcours de contrôle visuel ne couvre pas encore (signets, mode continu, actualités,
 * « Au hasard », recherche et réglages en taille normale). Chaque test part de réglages
 * vierges ; les captures sont rapatriées par Gradle avec les autres (captures/guide-*.png).
 */
class GuideTesteurCapturesTest {
    @get:Rule(order = 0)
    val composeRule = createComposeRule()

    @get:Rule(order = 1)
    val failureCapture = FailureCapture {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
            .joinToString("\n\n") { it.printTree() }
    }

    @Before
    fun setContent() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        listOf("reader_preferences", "reader_bookmarks", "reader_news").forEach { name ->
            context.getSharedPreferences(name, 0).edit().clear().commit()
        }
        composeRule.setContent {
            ProustTheme {
                ProustApp(autoHideChrome = false)
            }
        }
        waitForTag("reader_paginated")
        waitForTag("page_text")
    }

    @Test
    fun pagesEtSignets() {
        capture("guide-01-lecture-commandes")

        composeRule.onNodeWithTag("page_next").performClick()
        composeRule.waitForIdle()
        capture("guide-02-page-suivante")

        composeRule.onNodeWithTag("bookmark_toggle").performClick()
        waitForTag("bookmark_notice")
        capture("guide-03-signet-pose")

        openNavigation()
        capture("guide-04-sommaire-un-signet")

        composeRule.onNodeWithTag("navigation_bookmarks").performClick()
        waitForTag("bookmarks_screen")
        capture("guide-05-liste-des-signets")
    }

    @Test
    fun modeContinuEtAuHasard() {
        openNavigation()
        composeRule.onNodeWithTag("mode_continuous").performClick()
        waitForTag("reader_continuous")
        closeNavigationIfOpen()
        composeRule.waitForIdle()
        capture("guide-06-mode-continu")

        openNavigation()
        composeRule.onNodeWithTag("mode_pages").performClick()
        waitForTag("reader_paginated")
        openNavigation()
        composeRule.onNodeWithTag("section_random").performClick()
        waitForTag("random_visit_banner")
        composeRule.waitForIdle()
        capture("guide-07-au-hasard")
    }

    @Test
    fun actualites() {
        openNavigation()
        composeRule.onNodeWithTag("table_of_contents")
            .performScrollToNode(hasTestTag("navigation_news"))
        composeRule.onNodeWithTag("navigation_news").performClick()
        waitForTag("news_screen")
        capture("guide-08-actualites")
    }

    @Test
    fun rechercheTailleNormale() {
        composeRule.onNodeWithTag("search_open").performClick()
        waitForTag("search_field")
        capture("guide-09-recherche-vide")

        composeRule.onNodeWithTag("search_field").performTextInput("madeleine")
        composeRule.onNodeWithTag("search_field").performImeAction()
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithTag("search_result").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        capture("guide-10-recherche-resultats")
    }

    @Test
    fun reglagesTailleNormale() {
        composeRule.onNodeWithTag("typography_open").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Corps").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        capture("guide-11-reglages-haut")
        runCatching { composeRule.onAllNodesWithText("Marges")[0].performScrollTo() }
        runCatching { composeRule.onAllNodesWithText("Césures françaises")[0].performScrollTo() }
        composeRule.waitForIdle()
        capture("guide-12-reglages-bas")
    }

    private fun openNavigation() {
        if (composeRule.onAllNodesWithTag("table_of_contents").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag("navigation_open").performClick()
        }
        waitForTag("table_of_contents")
        composeRule.waitForIdle()
    }

    private fun closeNavigationIfOpen() {
        if (composeRule.onAllNodesWithTag("navigation_close").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("navigation_close").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("table_of_contents").fetchSemanticsNodes().isEmpty()
        }
    }

    private fun capture(name: String) = composeRule.saveCapture(name)

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
}

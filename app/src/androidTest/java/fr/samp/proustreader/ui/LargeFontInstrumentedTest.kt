package fr.samp.proustreader.ui

import fr.samp.proustreader.saveCapture
import androidx.compose.ui.test.isRoot
import fr.samp.proustreader.FailureCapture
import fr.samp.proustreader.printTree
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.services.storage.TestStorage
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Jalon « Android stabilisé », critère 9 : à 200 % d'échelle de police (le maximum proposé par
 * Android 14 et suivants), le lecteur, le sommaire, la recherche et les réglages restent
 * utilisables. Chaque étape est vérifiée puis capturée (`captures/grand-texte-*.png`).
 */
class LargeFontInstrumentedTest {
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
        context.getSharedPreferences("reader_preferences", 0).edit().clear().commit()
        context.getSharedPreferences("reader_bookmarks", 0).edit().clear().commit()
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                ProustTheme { ProustApp(autoHideChrome = false) }
            }
        }
        waitForTag("page_text")
    }

    @Test
    fun readerNavigationSearchAndSettingsStayUsableAtDoubleFontScale() {
        val first = pageText()
        assertTrue("La page doit contenir du texte à 200 %.", first.isNotBlank())
        listOf("navigation_open", "bookmark_toggle", "search_open", "typography_open", "page_next")
            .forEach { composeRule.onNodeWithTag(it).assertIsDisplayed() }
        capture("grand-texte-01-lecture")

        composeRule.onNodeWithTag("page_next").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) { pageText() != first }
        assertNotEquals(first, pageText())
        capture("grand-texte-02-page-suivante")

        composeRule.onNodeWithTag("navigation_open").performClick()
        waitForTag("table_of_contents")
        capture("grand-texte-03-sommaire")
        // Les sections restent atteignables : la liste défile avec les commandes.
        composeRule.onNodeWithTag("table_of_contents")
            .performScrollToNode(hasText("Section 002", substring = true))
        composeRule.onAllNodes(hasText("Section 002", substring = true))[0].assertIsDisplayed()
        capture("grand-texte-04-sommaire-sections")
        composeRule.onAllNodes(hasText("Section 002", substring = true))[0].performClick()
        waitForTag("page_text")
        showChromeIfHidden()

        composeRule.onNodeWithTag("typography_open").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Confort de lecture")).fetchSemanticsNodes().isNotEmpty()
        }
        // Limite du test : le panneau des réglages est une fenêtre distincte, qui reprend
        // l'échelle de police du système et non celle simulée ici ; la capture le montre à 100 %.
        capture("grand-texte-05-reglages")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Confort de lecture")).fetchSemanticsNodes().isEmpty()
        }

        showChromeIfHidden()
        composeRule.onNodeWithTag("search_open").performClick()
        waitForTag("search_field")
        composeRule.onNodeWithTag("search_field").performTextInput("madeleine")
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("search_result").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag("search_result")[0].assertIsDisplayed()
        capture("grand-texte-06-recherche")
        composeRule.onAllNodesWithTag("search_result")[0].performClick()
        waitForTag("page_text")
        composeRule.waitUntil(timeoutMillis = 30_000) { pageText().contains("madeleine", ignoreCase = true) }
        capture("grand-texte-07-occurrence")
    }

    private fun showChromeIfHidden() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("typography_open").fetchSemanticsNodes().isEmpty()) {
            val nodes = composeRule.onAllNodesWithTag("page_text")
            val count = nodes.fetchSemanticsNodes().size
            ((0 until count).map { nodes[it] }.firstOrNull { it.isDisplayed() } ?: nodes[0]).performClick()
            waitForTag("typography_open")
        }
    }

    private fun capture(name: String) = composeRule.saveCapture(name)

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun pageText(): String {
        composeRule.waitForIdle()
        val nodes = composeRule.onAllNodesWithTag("page_text")
        val count = nodes.fetchSemanticsNodes().size
        if (count == 0) return ""
        val visible = (0 until count).map { nodes[it] }.firstOrNull { it.isDisplayed() } ?: nodes[0]
        return visible.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)
            ?.joinToString(separator = "") { it.text }
            .orEmpty()
    }
}

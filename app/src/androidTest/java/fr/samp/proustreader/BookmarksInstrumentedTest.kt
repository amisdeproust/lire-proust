package fr.samp.proustreader

import androidx.compose.ui.test.isRoot
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

/**
 * Jalon « Android stabilisé », critère 6 : un signet se pose sur la page lue, survit à la
 * recréation de l'activité, rouvre exactement cette page depuis la liste des signets, puis
 * peut être retiré. Tout reste sur l'appareil.
 */
class BookmarksInstrumentedTest {
    @get:Rule(order = 0)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule(order = 1)
    val failureCapture = FailureCapture {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
            .joinToString("\n\n") { it.printTree() }
    }

    @Test
    fun bookmarkIsCreatedFoundAgainAndRemoved() {
        waitForTag("page_text")
        turnPages(2)
        val marked = pageText()

        showChromeIfHidden()
        composeRule.onNodeWithTag("bookmark_toggle").performClick()
        waitForTag("bookmark_notice")
        composeRule.onNodeWithTag("bookmark_notice", useUnmergedTree = true)
            .assert(hasTextContaining("Signet ajouté"))
        composeRule.onNodeWithTag("bookmark_toggle").assert(hasStateDescription("Page marquée"))

        turnPages(3)
        assertNotEquals("La lecture aurait dû avancer après le signet.", marked, pageText())

        // Le signet est enregistré : il survit à la recréation complète de l'activité.
        composeRule.activityRule.scenario.recreate()
        waitForTag("page_text")

        showChromeIfHidden()
        composeRule.onNodeWithTag("navigation_open").performClick()
        waitForTag("navigation_bookmarks")
        composeRule.onNodeWithTag("navigation_bookmark_count", useUnmergedTree = true).assertTextEquals("1 signet")
        composeRule.onNodeWithTag("navigation_bookmarks").performClick()
        waitForTag("bookmarks_list")
        val entries = composeRule.onAllNodes(hasTestTagPrefix("bookmark_entry_"))
        assertEquals(1, entries.fetchSemanticsNodes().size)
        entries[0].performClick()

        waitForTag("page_text")
        runCatching { composeRule.waitUntil(timeoutMillis = 30_000) { pageText() == marked } }
        val reopened = pageText()
        assertEquals(
            "Page marquée : « ${marked.take(120)} »\nPage rouverte : « ${reopened.take(120)} »",
            marked,
            reopened,
        )

        showChromeIfHidden()
        composeRule.onNodeWithTag("bookmark_toggle").assert(hasStateDescription("Page marquée"))
        composeRule.onNodeWithTag("bookmark_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasStateDescription("Page non marquée")).fetchSemanticsNodes().isNotEmpty()
        }

        showChromeIfHidden()
        composeRule.onNodeWithTag("navigation_open").performClick()
        waitForTag("navigation_bookmarks")
        composeRule.onNodeWithTag("navigation_bookmark_count", useUnmergedTree = true).assertTextEquals("Aucun signet")
        composeRule.onNodeWithTag("navigation_bookmarks").performClick()
        waitForTag("bookmarks_empty")
    }

    private fun turnPages(count: Int) {
        repeat(count) {
            showChromeIfHidden()
            val before = pageText()
            composeRule.onNodeWithTag("page_next").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText() != before }
        }
    }

    private fun showChromeIfHidden() {
        if (composeRule.onAllNodesWithTag("page_next").fetchSemanticsNodes().isEmpty()) {
            val nodes = composeRule.onAllNodesWithTag("page_text")
            val count = nodes.fetchSemanticsNodes().size
            ((0 until count).map { nodes[it] }.firstOrNull { it.isDisplayed() } ?: nodes[0]).performClick()
            waitForTag("page_next")
        }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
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

    private fun hasTestTagPrefix(prefix: String) = SemanticsMatcher("testTag commence par $prefix") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }

    private fun hasStateDescription(value: String) = SemanticsMatcher("stateDescription = $value") {
        it.config.getOrNull(SemanticsProperties.StateDescription) == value
    }

    private fun hasTextContaining(value: String) = SemanticsMatcher("texte contenant $value") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.contains(value) } == true ||
            node.children.any { child ->
                child.config.getOrNull(SemanticsProperties.Text)?.any { it.text.contains(value) } == true
            }
    }

    companion object {
        @JvmStatic
        @BeforeClass
        fun clearPreferences() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            context.getSharedPreferences("reader_preferences", 0).edit().clear().commit()
            context.getSharedPreferences("reader_bookmarks", 0).edit().clear().commit()
        }
    }
}

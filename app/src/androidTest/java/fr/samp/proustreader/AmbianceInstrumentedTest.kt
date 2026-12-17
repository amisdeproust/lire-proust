package fr.samp.proustreader

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.services.storage.TestStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

/**
 * Ambiances Ivoire, Sépia et Nuit (parité avec lireproust.fr) : le choix s'applique, survit à la
 * recréation de l'activité, et chaque ambiance est capturée (`captures/ambiance-*.png`) pour
 * contrôle visuel. Une recherche ouvre la page avec l'occurrence surlignée.
 */
class AmbianceInstrumentedTest {
    @get:Rule(order = 0)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule(order = 1)
    val failureCapture = FailureCapture {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
            .joinToString("\n\n") { it.printTree() }
    }

    private val preferences = InstrumentationRegistry.getInstrumentation().targetContext
        .getSharedPreferences("reader_preferences", 0)

    @Test
    fun ambianceIsAppliedKeptAfterRestartAndCaptured() {
        waitForTag("page_text")
        listOf("ivory" to "Ivory", "sepia" to "Sepia", "night" to "Night").forEach { (tag, name) ->
            chooseAmbiance(tag)
            composeRule.waitUntil(timeoutMillis = 10_000) { preferences.getString("ambiance", null) == name }
            closeSettings()
            capture("ambiance-$tag-lecture")
        }

        composeRule.activityRule.scenario.recreate()
        waitForTag("page_text")
        assertEquals("Night", preferences.getString("ambiance", null))
        showChromeIfHidden()
        composeRule.onNodeWithTag("typography_open").performClick()
        waitForTag("ambiance_night")
        composeRule.onNodeWithTag("ambiance_night").assertIsSelected()
        capture("ambiance-night-reglages")
        composeRule.onNodeWithTag("ambiance_ivory").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { preferences.getString("ambiance", null) == "Ivory" }
        closeSettings()
    }

    @Test
    fun searchResultOpensThePageWithTheOccurrenceHighlighted() {
        waitForTag("page_text")
        showChromeIfHidden()
        composeRule.onNodeWithTag("search_open").performClick()
        waitForTag("search_field")
        composeRule.onNodeWithTag("search_field").performTextInput("madeleine")
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("search_result").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag("search_result")[0].performClick()
        waitForTag("page_text")
        composeRule.waitUntil(timeoutMillis = 30_000) { highlightedWords().isNotEmpty() }
        val words = highlightedWords()
        assertTrue("Occurrence surlignée : $words", words.any { it.contains("madeleine", ignoreCase = true) })
        capture("recherche-occurrence-surlignee")
    }

    private fun highlightedWords(): List<String> {
        composeRule.waitForIdle()
        val nodes = composeRule.onAllNodesWithTag("page_text")
        val count = nodes.fetchSemanticsNodes().size
        if (count == 0) return emptyList()
        val visible = (0 until count).map { nodes[it] }.firstOrNull { it.isDisplayed() } ?: nodes[0]
        val texts = visible.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty()
        return texts.flatMap { text ->
            text.spanStyles
                .filter { it.item.background != Color.Unspecified && it.item.background.alpha > 0f }
                .map { text.text.substring(it.start, it.end) }
        }
    }

    private fun chooseAmbiance(tag: String) {
        showChromeIfHidden()
        composeRule.onNodeWithTag("typography_open").performClick()
        waitForTag("ambiance_$tag")
        composeRule.onNodeWithTag("ambiance_$tag").performClick()
        composeRule.onNodeWithTag("ambiance_$tag").assertIsSelected()
    }

    private fun closeSettings() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Confort de lecture")).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun capture(name: String) = composeRule.saveCapture(name)

    private fun showChromeIfHidden() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("typography_open").fetchSemanticsNodes().isEmpty()) {
            val nodes = composeRule.onAllNodesWithTag("page_text")
            val count = nodes.fetchSemanticsNodes().size
            ((0 until count).map { nodes[it] }.firstOrNull { it.isDisplayed() } ?: nodes[0]).performClick()
            waitForTag("typography_open")
        }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    companion object {
        @JvmStatic
        @BeforeClass
        fun clearPreferences() {
            InstrumentationRegistry.getInstrumentation().targetContext
                .getSharedPreferences("reader_preferences", 0).edit().clear().commit()
        }
    }
}

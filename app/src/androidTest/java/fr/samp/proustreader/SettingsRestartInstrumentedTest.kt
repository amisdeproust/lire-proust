package fr.samp.proustreader

import androidx.compose.ui.test.isRoot
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

/**
 * Jalon « Android stabilisé », critères 3 et 4 : un changement de profil typographique garde
 * la phrase en haut de la page ; après recréation de l'activité, le réglage et la page sont
 * restaurés.
 */
class SettingsRestartInstrumentedTest {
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
    fun typographyChangeKeepsTheSentenceAndSurvivesARestart() {
        waitForTag("page_text")
        repeat(3) {
            showChromeIfHidden()
            val before = pageText()
            composeRule.onNodeWithTag("page_next").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText().let { it.isNotEmpty() && it != before } }
        }
        val opening = pageText().trimStart().take(OPENING_LENGTH)

        showChromeIfHidden()
        composeRule.onNodeWithTag("typography_open").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Accessible")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasText("Accessible"))[0].performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { preferences.getFloat("font_size", 0f) == 22f }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Confort de lecture")).fetchSemanticsNodes().isEmpty()
        }
        runCatching { composeRule.waitUntil(timeoutMillis = 30_000) { pageText().trimStart().startsWith(opening) } }
        assertTrue(
            "Après le changement de profil, la page devrait commencer par « $opening » : « ${pageText().take(OPENING_LENGTH)} »",
            pageText().trimStart().startsWith(opening),
        )
        val page = pageText()

        composeRule.activityRule.scenario.recreate()

        waitForTag("page_text")
        assertEquals(22f, preferences.getFloat("font_size", 0f))
        assertFalse(preferences.getBoolean("justified", true))
        runCatching { composeRule.waitUntil(timeoutMillis = 30_000) { pageText() == page } }
        assertEquals("Page après redémarrage", page, pageText())
        showChromeIfHidden()
        composeRule.onNodeWithTag("typography_open").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("22 pt")).fetchSemanticsNodes().isNotEmpty()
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

    companion object {
        private const val OPENING_LENGTH = 60

        @JvmStatic
        @BeforeClass
        fun clearPreferences() {
            InstrumentationRegistry.getInstrumentation().targetContext
                .getSharedPreferences("reader_preferences", 0).edit().clear().commit()
        }
    }
}

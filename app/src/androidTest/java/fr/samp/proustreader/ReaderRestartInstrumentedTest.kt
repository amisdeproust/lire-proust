package fr.samp.proustreader

import androidx.compose.ui.test.isRoot
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

/**
 * Jalon « Android stabilisé », critère 4 : après recréation complète de l'activité (même
 * chemin que la rotation de l'écran ou la reprise après que le système a libéré
 * l'application), le lecteur rouvre exactement la page quittée. L'état en mémoire de
 * Compose est perdu : seule la position enregistrée permet de la retrouver.
 */
class ReaderRestartInstrumentedTest {
    @get:Rule(order = 0)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule(order = 1)
    val failureCapture = FailureCapture {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
            .joinToString("\n\n") { it.printTree() }
    }

    @Test
    fun recreatedActivityReopensTheSamePage() {
        waitForTag("page_text")
        // La barre se masque d'elle-même ; un toucher au centre la rappelle si besoin.
        repeat(3) {
            showChromeIfHidden()
            val before = pageText()
            composeRule.onNodeWithTag("page_next").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText() != before }
        }
        val preferences = InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("reader_preferences", 0)
        composeRule.waitUntil(timeoutMillis = 30_000) {
            preferences.getInt("ordinal", 0) > 0 || preferences.getInt("character_offset", 0) > 0
        }
        val page = pageText()

        composeRule.activityRule.scenario.recreate()

        waitForTag("page_text")
        runCatching { composeRule.waitUntil(timeoutMillis = 30_000) { pageText() == page } }
        val after = pageText()
        assertEquals(
            "Page avant : « ${page.take(120)} »\nPage après : « ${after.take(120)} »\n" +
                "Position enregistrée : ordinal ${preferences.getInt("ordinal", -1)}, " +
                "décalage ${preferences.getInt("character_offset", -1)}",
            page,
            after,
        )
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
        @JvmStatic
        @BeforeClass
        fun clearPreferences() {
            InstrumentationRegistry.getInstrumentation().targetContext
                .getSharedPreferences("reader_preferences", 0).edit().clear().commit()
        }
    }
}

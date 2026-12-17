package fr.samp.proustreader

import androidx.compose.ui.test.isRoot
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

/**
 * Jalon « Android stabilisé », critère 3 : une vraie rotation (portrait, paysage, portrait)
 * garde la position. En paysage, la page n'a pas la même longueur mais commence par la même
 * phrase ; revenu en portrait, le lecteur retrouve exactement la page quittée.
 */
class RotationInstrumentedTest {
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
    fun rotatingToLandscapeAndBackKeepsThePosition() {
        setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT)
        waitForTag("page_text")
        repeat(3) {
            showChromeIfHidden()
            val before = pageText()
            composeRule.onNodeWithTag("page_next").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText() != before }
        }
        composeRule.waitUntil(timeoutMillis = 30_000) { savedAnchor().second > 0 || savedAnchor().third > 0 }
        val portraitPage = pageText()
        val anchor = savedAnchor()

        setOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE)
        waitForTag("page_text")
        val opening = portraitPage.trimStart().take(OPENING_LENGTH)
        runCatching { composeRule.waitUntil(timeoutMillis = 30_000) { pageText().trimStart().startsWith(opening) } }
        val landscapePage = pageText()
        assertTrue(
            "En paysage, la page devrait commencer par « $opening » ; elle commence par « ${landscapePage.take(OPENING_LENGTH)} ».",
            landscapePage.trimStart().startsWith(opening),
        )
        assertEquals("Ancrage enregistré après la rotation", anchor, savedAnchor())

        setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT)
        waitForTag("page_text")
        runCatching { composeRule.waitUntil(timeoutMillis = 30_000) { pageText() == portraitPage } }
        val after = pageText()
        assertEquals(
            "Page avant : « ${portraitPage.take(120)} »\nPage après : « ${after.take(120)} »",
            portraitPage,
            after,
        )
        composeRule.activityRule.scenario.onActivity {
            it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    private fun setOrientation(requested: Int, expected: Int) {
        composeRule.activityRule.scenario.onActivity { it.requestedOrientation = requested }
        composeRule.waitUntil(timeoutMillis = 30_000) {
            var current = Configuration.ORIENTATION_UNDEFINED
            composeRule.activityRule.scenario.onActivity { current = it.resources.configuration.orientation }
            current == expected
        }
        composeRule.waitForIdle()
    }

    private fun savedAnchor() = Triple(
        preferences.getString("volume_id", null),
        preferences.getInt("ordinal", 0),
        preferences.getInt("character_offset", 0),
    )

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

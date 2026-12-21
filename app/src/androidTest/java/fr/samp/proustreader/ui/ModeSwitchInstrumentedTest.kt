package fr.samp.proustreader.ui

import androidx.compose.ui.test.isRoot
import fr.samp.proustreader.FailureCapture
import fr.samp.proustreader.printTree
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Jalon « Android stabilisé », critère 3 : passer de la lecture par pages à la lecture continue,
 * puis revenir, conserve la position à la ligne près, y compris au milieu d'un long paragraphe
 * (le premier paragraphe de Combray couvre plusieurs pages).
 */
class ModeSwitchInstrumentedTest {
    @get:Rule(order = 0)
    val composeRule = createComposeRule()

    @get:Rule(order = 1)
    val failureCapture = FailureCapture {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
            .joinToString("\n\n") { it.printTree() }
    }

    private val preferences = InstrumentationRegistry.getInstrumentation().targetContext
        .getSharedPreferences("reader_preferences", 0)

    @Before
    fun setContent() {
        preferences.edit().clear().commit()
        composeRule.setContent {
            ProustTheme { ProustApp(autoHideChrome = false) }
        }
        waitForTag("page_text")
    }

    @Test
    fun switchingModesKeepsThePositionInsideALongParagraph() {
        var turns = 0
        while (preferences.getInt("character_offset", 0) == 0 && turns < 15) {
            val before = pageText()
            composeRule.onNodeWithTag("page_next").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText() != before }
            composeRule.waitForIdle()
            turns += 1
        }
        val ordinal = preferences.getInt("ordinal", -1)
        val offset = preferences.getInt("character_offset", -1)
        assertTrue("La lecture par pages aurait dû atteindre le milieu d'un paragraphe.", offset > 0)
        val page = pageText()

        composeRule.onNodeWithTag("navigation_open").performClick()
        composeRule.onNodeWithTag("mode_continuous").performClick()
        composeRule.onNodeWithTag("navigation_close").performClick()
        waitForTag("reader_continuous")
        runCatching {
            composeRule.waitUntil(timeoutMillis = 30_000) {
                preferences.getString("reading_mode", null) == "Continuous" &&
                    preferences.getInt("ordinal", -1) == ordinal &&
                    preferences.getInt("character_offset", -1) == offset
            }
        }
        assertEquals(
            "Position en lecture continue (ordinal, décalage)",
            ordinal to offset,
            preferences.getInt("ordinal", -1) to preferences.getInt("character_offset", -1),
        )

        composeRule.onNodeWithTag("navigation_open").performClick()
        composeRule.onNodeWithTag("mode_pages").performClick()
        composeRule.onNodeWithTag("navigation_close").performClick()
        waitForTag("page_text")
        runCatching { composeRule.waitUntil(timeoutMillis = 30_000) { pageText() == page } }
        val after = pageText()
        assertEquals(
            "Page avant : « ${page.take(120)} »\nPage après : « ${after.take(120)} »",
            page,
            after,
        )
    }

    /**
     * A5 du retour de test du 20/12/2026 : après avoir fait défiler le texte en lecture continue,
     * le retour au mode Pages ramenait au début de la section au lieu du passage lu.
     */
    @Test
    fun returningToPagesAfterScrollingKeepsTheContinuousPosition() {
        composeRule.onNodeWithTag("navigation_open").performClick()
        composeRule.onNodeWithTag("mode_continuous").performClick()
        composeRule.onNodeWithTag("navigation_close").performClick()
        waitForTag("reader_continuous")
        composeRule.waitForIdle()
        repeat(6) {
            composeRule.onNodeWithTag("reader_continuous").performTouchInput { swipeUp() }
            composeRule.waitForIdle()
        }
        Thread.sleep(1_000)
        composeRule.waitForIdle()
        val ordinal = preferences.getInt("ordinal", -1)
        val offset = preferences.getInt("character_offset", -1)
        assertTrue("Le défilement aurait dû dépasser les premiers passages (ordinal $ordinal)", ordinal > 3)
        val repository = fr.samp.proustreader.data.CorpusRepository(
            InstrumentationRegistry.getInstrumentation().targetContext,
        )
        val passage = repository.loadPassages("swann").first { it.ordinal == ordinal }
        val expected = passage.text.substring(offset.coerceIn(0, passage.text.length)).take(40)
            .replace(Regex("\\s+"), " ").trim()

        composeRule.onNodeWithTag("navigation_open").performClick()
        composeRule.onNodeWithTag("mode_pages").performClick()
        composeRule.onNodeWithTag("navigation_close").performClick()
        waitForTag("page_text")
        runCatching {
            composeRule.waitUntil(timeoutMillis = 30_000) {
                pageText().replace(Regex("\\s+"), " ").contains(expected)
            }
        }
        val page = pageText().replace(Regex("\\s+"), " ")
        assertTrue(
            "Passage lu en continu (ordinal $ordinal, décalage $offset) : « $expected »\nPage affichée : « ${page.take(160)} »",
            page.contains(expected),
        )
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
}

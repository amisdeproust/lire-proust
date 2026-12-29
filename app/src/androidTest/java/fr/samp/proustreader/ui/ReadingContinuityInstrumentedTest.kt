package fr.samp.proustreader.ui

import androidx.compose.ui.test.isRoot
import fr.samp.proustreader.FailureCapture
import fr.samp.proustreader.printTree
import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.getOrNull
import androidx.test.platform.app.InstrumentationRegistry
import fr.samp.proustreader.data.CORPUS_LAYOUT
import fr.samp.proustreader.data.CorpusRepository
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Jalon « Android stabilisé », critère 2 : chacun des sept volumes se lit jusqu'à sa
 * dernière page. Le lecteur est ouvert sur le dernier passage du volume, puis on tourne
 * les pages jusqu'à ce que « page suivante » se désactive : la dernière page doit alors
 * montrer la fin du texte du volume.
 */
class ReadingContinuityInstrumentedTest {
    @get:Rule(order = 0)
    val composeRule = createComposeRule()

    @get:Rule(order = 1)
    val failureCapture = FailureCapture {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
            .joinToString("\n\n") { it.printTree() }
    }

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun swannEndsOnItsLastPage() = readsToTheEnd(0)
    @Test fun jeunesFillesEndsOnItsLastPage() = readsToTheEnd(1)
    @Test fun guermantesEndsOnItsLastPage() = readsToTheEnd(2)
    @Test fun sodomeEndsOnItsLastPage() = readsToTheEnd(3)
    @Test fun prisonniereEndsOnItsLastPage() = readsToTheEnd(4)
    @Test fun albertineEndsOnItsLastPage() = readsToTheEnd(5)
    @Test fun tempsRetrouveEndsOnItsLastPage() = readsToTheEnd(6)

    private fun readsToTheEnd(volumeIndex: Int) {
        val repository = CorpusRepository(context)
        val volume = repository.loadVolumes()[volumeIndex]
        val last = repository.loadPassages(volume.id).last()
        val lastWords = normalized(last.text).takeLast(LAST_WORDS_LENGTH)

        context.getSharedPreferences("reader_preferences", 0).edit()
            .clear()
            .putString("volume_id", volume.id)
            .putInt("ordinal", last.ordinal)
            .putInt("corpus_layout", CORPUS_LAYOUT)
            .putInt("character_offset", 0)
            .commit()
        composeRule.setContent { ProustTheme { ProustApp(autoHideChrome = false) } }
        waitForTag("page_text")

        var turns = 0
        while (isEnabled("page_next") && turns < MAX_TURNS) {
            val before = pageText()
            composeRule.onNodeWithTag("page_next").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) {
                pageText() != before || !isEnabled("page_next")
            }
            turns++
        }
        assertFalse("${volume.id} : la page suivante reste active après $MAX_TURNS pages", isEnabled("page_next"))
        assertTrue(
            "${volume.id} : la dernière page ne montre pas la fin du volume « $lastWords »",
            normalized(pageText()).contains(lastWords),
        )
    }

    /**
     * Douze pages consécutives, à travers plusieurs fenêtres de chargement, se suivent sans
     * qu'aucun mot ne manque ni ne soit répété : chaque page commence où finit la précédente.
     */
    @Test
    fun consecutivePagesFollowEachOtherWithoutGapAcrossWindows() {
        val repository = CorpusRepository(context)
        val start = repository.ordinalOfParagraph("swann", "t1-p0002")!!
        val corpus = normalized(
            repository.loadPassages("swann").filter { it.ordinal in start..start + 40 }.joinToString(" ") { it.text },
        )
        context.getSharedPreferences("reader_preferences", 0).edit()
            .clear()
            .putString("volume_id", "swann")
            .putInt("ordinal", start)
            .putInt("corpus_layout", CORPUS_LAYOUT)
            .putInt("character_offset", 0)
            .commit()
        composeRule.setContent { ProustTheme { ProustApp(autoHideChrome = false) } }
        waitForTag("page_text")

        var expected = 0
        repeat(CONSECUTIVE_PAGES) { index ->
            val page = normalized(pageText())
            val found = corpus.indexOf(page, startIndex = (expected - 1).coerceAtLeast(0))
            assertTrue(
                "Page ${index + 1} introuvable à la suite de la précédente : « ${page.take(80)} »",
                found >= 0,
            )
            assertTrue(
                "Page ${index + 1} : ${found - expected} caractères sautés ou répétés avant « ${page.take(80)} »",
                found in (expected - 1)..(expected + 1),
            )
            expected = found + page.length
            val before = pageText()
            composeRule.onNodeWithTag("page_next").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText().let { it.isNotEmpty() && it != before } }
        }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun isEnabled(tag: String): Boolean {
        composeRule.waitForIdle()
        val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.config.getOrNull(SemanticsProperties.Disabled) == null
    }

    private fun visiblePage(): SemanticsNodeInteraction? {
        val nodes = composeRule.onAllNodesWithTag("page_text")
        val count = nodes.fetchSemanticsNodes().size
        if (count == 0) return null
        for (i in 0 until count) {
            if (nodes[i].isDisplayed()) return nodes[i]
        }
        return nodes[0]
    }

    private fun pageText(): String {
        composeRule.waitForIdle()
        val node = visiblePage()?.fetchSemanticsNode() ?: return ""
        return node.config.getOrNull(SemanticsProperties.Text)
            ?.joinToString(separator = "") { it.text }
            .orEmpty()
    }

    private fun normalized(text: String): String =
        text.replace('­'.toString(), "").replace(Regex("\\s+"), " ").trim()

    private companion object {
        const val MAX_TURNS = 40
        const val LAST_WORDS_LENGTH = 40
        const val CONSECUTIVE_PAGES = 12
    }
}

package fr.samp.proustreader.ui

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.swipeLeft
import androidx.test.platform.app.InstrumentationRegistry
import fr.samp.proustreader.FailureCapture
import fr.samp.proustreader.data.CorpusRepository
import fr.samp.proustreader.printTree
import fr.samp.proustreader.saveCapture
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Anomalies du retour de test du 20/12/2026 (APK b8d66a1, Galaxy S24 Ultra) :
 * A1 (dédicace réduite à « e » au retour en arrière), A2 (le bord de l'écran ne tourne pas
 * la page), A3 (le glissement cesse de marcher après quelques pages), A4 (point final répété
 * en haut de la page suivante).
 */
class PageTurnGesturesInstrumentedTest {
    @get:Rule(order = 0)
    val composeRule = createComposeRule()

    @get:Rule(order = 1)
    val failureCapture = FailureCapture {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
            .joinToString("\n\n") { it.printTree() }
    }

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    /** A3 : vingt glissements de suite, à travers plusieurs fenêtres, tournent chacun une page. */
    @Test
    fun swipingKeepsTurningPagesAcrossWindows() {
        val corpus = swannCorpus()
        openSwannAt(ordinal = 3)

        var expected = 0
        repeat(SWIPED_PAGES) { index ->
            expected = assertFollows(corpus, normalized(pageText()), expected, index)
            val before = pageText()
            composeRule.onNodeWithTag("reader_paginated").performTouchInput { swipeLeft() }
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText().let { it.isNotEmpty() && it != before } }
            if (index == 5) composeRule.saveCapture("retour-testeur-glissement")
        }
    }

    /** A2 : toucher la marge, au bord de l'écran, tourne la page dans les deux sens. */
    @Test
    fun touchingTheScreenEdgeInsideTheMarginTurnsThePage() {
        openSwannAt(ordinal = 3)
        val firstPage = pageText()
        val viewport = composeRule.onNodeWithTag("reader_paginated").fetchSemanticsNode().boundsInRoot
        val textBounds = visiblePage().fetchSemanticsNode().boundsInRoot
        // Le point touché est dans la marge, hors de la colonne de texte.
        assertTrue("La marge droite est vide", textBounds.right < viewport.right - 4f)

        composeRule.onNodeWithTag("reader_paginated").performTouchInput {
            click(Offset(width - 4f, height * 0.5f))
        }
        composeRule.waitUntil(timeoutMillis = 30_000) { pageText() != firstPage }

        composeRule.onNodeWithTag("reader_paginated").performTouchInput {
            click(Offset(4f, height * 0.5f))
        }
        composeRule.waitUntil(timeoutMillis = 30_000) { pageText() == firstPage }
    }

    /**
     * A1, A4 : en remontant page par page à travers plusieurs fenêtres, chaque page finit là où
     * commence la page lue juste après, et aucune ne commence par un caractère isolé (« e »,
     * « . ») coupé du passage précédent. Le retour au début du volume montre la dédicace entière.
     */
    @Test
    fun previousPagesFollowEachOtherBackwardToTheDedication() {
        val corpus = swannCorpus()
        openSwannAt(ordinal = 14)

        var next = normalized(pageText())
        var turns = 0
        while (isEnabled("page_previous") && turns < MAX_BACKWARD_TURNS) {
            val before = pageText()
            composeRule.onNodeWithTag("page_previous").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText().let { it.isNotEmpty() && it != before } }
            val page = normalized(pageText())
            assertFalse(
                "Page commencée par un caractère isolé : « ${page.take(40)} »",
                ISOLATED_START.containsMatchIn(page),
            )
            val pageStart = corpus.indexOf(page.take(PROBE_LENGTH))
            val nextStart = corpus.indexOf(next.take(PROBE_LENGTH))
            if (pageStart >= 0 && nextStart >= 0) {
                val pageEnd = corpus.indexOf(page.takeLast(PROBE_LENGTH), startIndex = pageStart) + PROBE_LENGTH.coerceAtMost(page.length)
                assertTrue(
                    "La page « ${page.takeLast(40)} » ne finit pas où commence la suivante « ${next.take(40)} »",
                    nextStart - pageEnd in -1..1,
                )
            }
            next = page
            turns++
        }
        composeRule.saveCapture("retour-testeur-debut-du-volume")
        assertTrue(
            "La dédicace n'est pas entière en tête du volume : « ${next.take(80)} »",
            next.contains("À Monsieur Gaston Calmette"),
        )
    }

    /**
     * Retour de test du 26/12 : après quelques pages lues depuis le début du volume, le retour
     * en arrière doit remontrer exactement les mêmes pages, sans page de titre en double (d'abord
     * sans la dédicace, puis avec).
     */
    @Test
    fun goingBackFromTheVolumeStartShowsTheSamePagesAsGoingForward() {
        openSwannAt(ordinal = 0)
        val forward = mutableListOf(normalized(pageText()))
        repeat(FORWARD_THEN_BACK_PAGES) {
            val before = pageText()
            composeRule.onNodeWithTag("page_next").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText().let { it.isNotEmpty() && it != before } }
            forward += normalized(pageText())
        }
        val backward = mutableListOf(forward.last())
        var turns = 0
        while (isEnabled("page_previous") && turns < MAX_BACKWARD_TURNS) {
            val before = pageText()
            composeRule.onNodeWithTag("page_previous").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText().let { it.isNotEmpty() && it != before } }
            // La page peut être recalculée juste après l'arrivée d'une nouvelle fenêtre.
            composeRule.waitForIdle()
            backward += normalized(pageText())
            turns++
        }
        composeRule.saveCapture("retour-testeur-26-12-debut-du-volume")
        fun describe(pages: List<String>) = pages.mapIndexed { i, page ->
            "  ${i + 1}. « ${page.take(50)} … ${page.takeLast(30)} »"
        }.joinToString("\n")
        assertTrue(
            "Pages en avant :\n${describe(forward)}\nPages en arrière :\n${describe(backward)}",
            backward == forward.reversed(),
        )
    }

    /**
     * Suite du retour de test du 26/12 : lecture reprise au milieu du texte (application rouverte,
     * signet, sommaire), donc sans pages déjà lues à rouvrir. En remontant au début du volume, la
     * dédicace et les titres forment une seule page, montrée une seule fois.
     */
    @Test
    fun goingBackAfterResumingShowsTheTitlePageOnceAndWhole() {
        openSwannAt(ordinal = 6)
        val backward = mutableListOf(normalized(pageText()))
        while (isEnabled("page_previous") && backward.size <= MAX_BACKWARD_TURNS) {
            val before = pageText()
            composeRule.onNodeWithTag("page_previous").performClick()
            composeRule.waitUntil(timeoutMillis = 30_000) { pageText().let { it.isNotEmpty() && it != before } }
            composeRule.waitForIdle()
            backward += normalized(pageText())
        }
        composeRule.saveCapture("retour-au-debut-apres-reprise")
        val description = backward.mapIndexed { i, page ->
            "  ${i + 1}. « ${page.take(50)} … ${page.takeLast(30)} »"
        }.joinToString("\n")
        assertTrue(
            "La première page n'est pas entière :\n$description",
            backward.last() == "À Monsieur Gaston Calmette Comme un témoignage de profonde et affectueuse reconnaissance. " +
                "Marcel Proust Première partie Combray I",
        )
        assertTrue(
            "Le titre apparaît sur plusieurs pages :\n$description",
            backward.count { it.contains("Première partie") } == 1,
        )
        assertTrue(
            "La page qui suit le titre ne commence pas le texte :\n$description",
            backward[backward.lastIndex - 1].startsWith("Longtemps, je me suis couché"),
        )
    }

    private fun swannCorpus(): String {
        val repository = CorpusRepository(context)
        return normalized(
            repository.loadPassages("swann").filter { it.ordinal <= 62 }.joinToString(" ") { passage ->
                if (passage.isDedication()) formatDedication(passage.text)
                else if (passage.isDisplayHeading()) formatReaderHeading(passage.text)
                else passage.text
            },
        )
    }

    private fun assertFollows(corpus: String, page: String, expected: Int, index: Int): Int {
        val found = corpus.indexOf(page, startIndex = (expected - 1).coerceAtLeast(0))
        assertTrue("Page ${index + 1} introuvable à la suite de la précédente : « ${page.take(80)} »", found >= 0)
        assertTrue(
            "Page ${index + 1} : ${found - expected} caractères sautés ou répétés avant « ${page.take(80)} »",
            index == 0 || found in (expected - 1)..(expected + 1),
        )
        return found + page.length
    }

    /**
     * [ordinal] : numéro du passage dans le corpus d'avant les passages rétablis (3 : « Longtemps,
     * je me suis couché… »). L'application le convertit à l'ouverture, comme après une mise à jour.
     */
    private fun openSwannAt(ordinal: Int) {
        context.getSharedPreferences("reader_preferences", 0).edit()
            .clear()
            .putString("volume_id", "swann")
            .putInt("ordinal", ordinal)
            .putInt("character_offset", 0)
            .commit()
        composeRule.setContent { ProustTheme { ProustApp(autoHideChrome = false) } }
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithTag("page_text").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun isEnabled(tag: String): Boolean {
        composeRule.waitForIdle()
        val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.config.getOrNull(SemanticsProperties.Disabled) == null
    }

    private fun visiblePage(): SemanticsNodeInteraction {
        val nodes = composeRule.onAllNodesWithTag("page_text")
        val count = nodes.fetchSemanticsNodes().size
        for (i in 0 until count) {
            if (nodes[i].isDisplayed()) return nodes[i]
        }
        return nodes[0]
    }

    private fun pageText(): String {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("page_text").fetchSemanticsNodes().isEmpty()) return ""
        return visiblePage().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)
            ?.joinToString(separator = "") { it.text }
            .orEmpty()
    }

    private fun normalized(text: String): String =
        text.replace('\u00AD'.toString(), "").replace(Regex("\\s+"), " ").trim()

    private companion object {
        const val SWIPED_PAGES = 20
        const val MAX_BACKWARD_TURNS = 40
        const val FORWARD_THEN_BACK_PAGES = 8
        const val PROBE_LENGTH = 30

        /** Ponctuation ou lettre seule (hors « a », « à », « y »…) en tête de page, suivie d'un blanc. */
        val ISOLATED_START = Regex("^([.,;:!?»]|[b-hj-xz])( |$)")
    }
}

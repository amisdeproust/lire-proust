package fr.samp.proustreader.ui

import androidx.compose.ui.test.isRoot
import fr.samp.proustreader.FailureCapture
import fr.samp.proustreader.printTree
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.click
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.platform.app.InstrumentationRegistry
import android.os.SystemClock
import fr.samp.proustreader.data.CorpusRepository
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProustAppInstrumentedTest {
    @get:Rule(order = 0)
    val composeRule = createComposeRule()

    @get:Rule(order = 1)
    val failureCapture = FailureCapture {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
            .joinToString("\n\n") { it.printTree() }
    }

    @Before
    fun setContent() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("reader_preferences", 0)
            .edit()
            .clear()
            .commit()
        composeRule.setContent {
            ProustTheme {
                ProustApp(autoHideChrome = false)
            }
        }
        waitForTag("reader_paginated")
    }

    @Test
    fun switchesBetweenPaginatedAndContinuousReading() {
        composeRule.onNodeWithTag("reader_paginated").assertExists()

        composeRule.onNodeWithTag("navigation_open").performClick()
        composeRule.onNodeWithTag("mode_continuous").performClick()
        waitForTag("reader_continuous")

        composeRule.onNodeWithTag("mode_pages").performClick()
        waitForTag("reader_paginated")
    }

    @Test
    fun explicitPaginationButtonsMoveBetweenPages() {
        composeRule.onNodeWithTag("page_previous").assertExists()
            .assertIsNotEnabled()
        composeRule.onNodeWithTag("volume_progress").assertExists()
        val firstPage = pageText()
        composeRule.onNodeWithTag("page_next").assertExists().performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) { pageText() != firstPage }
        composeRule.waitUntil(timeoutMillis = 30_000) {
            val preferences = InstrumentationRegistry.getInstrumentation().targetContext
                .getSharedPreferences("reader_preferences", 0)
            preferences.getInt("ordinal", 0) > 0 ||
                preferences.getInt("character_offset", 0) > 0
        }
        // La barre indique la division en cours : « Combray » (titre éditorial vérifié,
        // et non plus l'intitulé en capitales de l'ancien corpus).
        assertTrue(
            composeRule.onAllNodesWithText("Combray", substring = true, ignoreCase = true)
                .fetchSemanticsNodes()
                .isNotEmpty(),
        )
        composeRule.onNodeWithTag("page_previous").assertIsEnabled()

        composeRule.onNodeWithTag("page_previous").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) { pageText() == firstPage }
    }

    @Test
    fun lateralTapZonesTurnPagesInBothDirections() {
        val firstPage = pageText()
        val firstNode = visiblePageNode()
        val firstBounds = firstNode.fetchSemanticsNode().boundsInRoot
        firstNode.performTouchInput {
            click(Offset(firstBounds.width * 0.90f, firstBounds.height * 0.50f))
        }
        composeRule.waitUntil(timeoutMillis = 30_000) { pageText() != firstPage }

        val secondNode = visiblePageNode()
        val secondBounds = secondNode.fetchSemanticsNode().boundsInRoot
        secondNode.performTouchInput {
            click(Offset(secondBounds.width * 0.10f, secondBounds.height * 0.50f))
        }
        composeRule.waitUntil(timeoutMillis = 30_000) { pageText() == firstPage }
    }

    @Test
    fun chromeIsDiscoverableAndPrimaryTargetsAreLargeEnough() {
        assertTouchTarget("page_previous")
        assertTouchTarget("page_next")
        assertTouchTarget("navigation_open")

        val pageBefore = visiblePageBounds()
        val textBefore = pageText()
        composeRule.onAllNodesWithTag("page_text")[0].performTouchInput { click() }
        composeRule.onNodeWithTag("navigation_open").assertDoesNotExist()
        assertEquals(textBefore, pageText())
        assertEquals(pageBefore, visiblePageBounds())
        composeRule.onAllNodesWithTag("page_text")[0].performTouchInput { click() }
        composeRule.onNodeWithTag("navigation_open").assertExists()
        assertEquals(textBefore, pageText())
        assertEquals(pageBefore, visiblePageBounds())

        val viewport = composeRule.onNodeWithTag("reading_viewport")
            .fetchSemanticsNode().boundsInRoot
        val maximumPermanentInset = 20f * composeRule.density.density
        assertTrue(pageBefore.top - viewport.top <= maximumPermanentInset)
        assertTrue(viewport.bottom - pageBefore.bottom <= maximumPermanentInset)
    }

    @Test
    fun tableOfContentsIsAvailableFromTheReader() {
        composeRule.onNodeWithTag("navigation_open").performClick()
        composeRule.onNodeWithTag("volume_selector").assertExists()
        composeRule.onNodeWithTag("table_of_contents").assertExists()
        assertTrue(composeRule.onAllNodesWithText("Combray", substring = true).fetchSemanticsNodes().isNotEmpty())
        scrollTocTo(swannEntryTag("Un amour de Swann"))
        assertTrue(composeRule.onAllNodesWithText("Un amour de Swann", substring = true).fetchSemanticsNodes().isNotEmpty())
        scrollTocTo(swannEntryTag("Noms de pays"))
        assertTrue(composeRule.onAllNodesWithText("Noms de pays", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun creditsIdentifyDeveloperCorpusLicenseAndTypeface() {
        composeRule.onNodeWithTag("navigation_open").performClick()
        composeRule.onNodeWithTag("credits_open").performClick()
        composeRule.onNodeWithTag("credits_screen").assertExists()
        composeRule.onNodeWithTag("credits_developer").assertExists()
        assertTrue(
            composeRule.onAllNodesWithText("Eric Unger", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty(),
        )

        composeRule.onNodeWithTag("credits_list")
            .performScrollToNode(hasTestTag("credits_wikisource"))
        assertTrue(
            composeRule.onAllNodesWithText("lireproust.fr", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty(),
        )

        composeRule.onNodeWithTag("credits_close").performClick()
        waitForTag("table_of_contents")
        composeRule.onNodeWithTag("table_of_contents").assertExists()
    }

    @Test
    fun tableOfContentsEntryNavigatesToNamesOfPlaces() {
        composeRule.onNodeWithTag("navigation_open").performClick()
        scrollTocTo(swannEntryTag("Noms de pays"))
        composeRule.onNodeWithTag(swannEntryTag("Noms de pays")).performClick()
        waitForTag("page_text")

        composeRule.waitUntil(timeoutMillis = 30_000) {
            pageText().contains("NOMS DE PAYS", ignoreCase = true)
        }
    }

    @Test
    fun changingVolumeExposesAndOpensItsEditorialDivisions() {
        composeRule.onNodeWithTag("navigation_open").performClick()
        waitForTag("volume_selector")
        composeRule.onNodeWithTag("volume_selector").performClick()
        waitForTag("volume_option_jeunes-filles")
        composeRule.onNodeWithTag("volume_option_jeunes-filles").performClick()

        // Le sommaire liste aussi les sections : la deuxième partie se trouve après une quarantaine
        // d'entrées et n'est composée qu'une fois amenée à l'écran.
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithText("Autour de Mme Swann", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        scrollTocTo("toc_entry_321_0")
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithText("Noms de pays : le pays", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            composeRule.onAllNodesWithText("Troisième partie", substring = true)
                .fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithTag("toc_entry_321_0").performClick()
        waitForTag("page_text")
        composeRule.waitUntil(timeoutMillis = 30_000) {
            pageText().contains("J’étais arrivé à une presque complète indifférence", ignoreCase = true)
        }
    }

    @Test
    fun openingTheLargestVolumeSectionStaysBelowTheAnrThreshold() {
        composeRule.onNodeWithTag("navigation_open").performClick()
        composeRule.onNodeWithTag("volume_selector").performClick()
        waitForTag("volume_option_temps-retrouve")
        composeRule.onNodeWithTag("volume_option_temps-retrouve").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Tansonville", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        val startedAt = SystemClock.elapsedRealtime()
        composeRule.onNodeWithTag("toc_entry_0_0").performClick()
        waitForTag("page_text")
        val elapsed = SystemClock.elapsedRealtime() - startedAt

        assertTrue("Opening Tansonville took ${elapsed}ms", elapsed < 10_000)
    }

    @Test
    fun selectingASearchResultOpensTheMatchingPassage() {
        composeRule.onNodeWithTag("search_open").performClick()
        composeRule.onNodeWithTag("search_filter_all").assertExists()
        composeRule.onNodeWithTag("search_exact_phrase").assertExists()
        composeRule.onNodeWithTag("search_field").performTextInput("madeleine")
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("search_result").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onAllNodesWithTag("search_result")[0].performClick()
        waitForTag("page_text")

        val visiblePage = pageText()
        assertTrue(
            "The opened page did not contain the occurrence: $visiblePage",
            visiblePage.contains("madeleine", ignoreCase = true),
        )
    }

    /** Entrée du sommaire de *Swann*, repérée par son titre : son ordinal suit le corpus. */
    private fun swannEntryTag(title: String): String {
        val entry = CorpusRepository(InstrumentationRegistry.getInstrumentation().targetContext)
            .loadTableOfContents("swann").first { title in it.title }
        return "toc_entry_${entry.ordinal}_${entry.characterOffset}"
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun scrollTocTo(tag: String) {
        composeRule.onNodeWithTag("table_of_contents")
            .performScrollToNode(hasTestTag(tag))
    }

    private fun pageText(): String {
        composeRule.waitForIdle()
        val visiblePage = visiblePageNode().fetchSemanticsNode()
        return visiblePage.config[SemanticsProperties.Text]
            .joinToString(separator = "") { it.text }
    }

    private fun visiblePageNode() = composeRule.onAllNodesWithTag("page_text")
        .let { pages ->
            (0 until pages.fetchSemanticsNodes().size)
                .map { pages[it] }
                .first { it.isDisplayed() }
        }

    private fun visiblePageBounds() = composeRule.onAllNodesWithTag("page_text")
        .let { pages ->
            (0 until pages.fetchSemanticsNodes().size)
                .map { pages[it] }
                .first { it.isDisplayed() }
                .fetchSemanticsNode()
                .boundsInRoot
        }


    @Test
    fun randomSectionKeepsTheResumePointUntilTheReaderChooses() {
        fun saved(): Triple<String?, Int, Int> {
            val preferences = InstrumentationRegistry.getInstrumentation().targetContext
                .getSharedPreferences("reader_preferences", 0)
            return Triple(
                preferences.getString("volume_id", null),
                preferences.getInt("ordinal", 0),
                preferences.getInt("character_offset", 0),
            )
        }
        composeRule.waitUntil(timeoutMillis = 30_000) { saved().first != null }
        val resume = saved()

        // « Au hasard » : le passage s'ouvre, le point de reprise ne bouge pas.
        composeRule.onNodeWithTag("navigation_open").performClick()
        waitForTag("section_random")
        composeRule.onNodeWithTag("section_random").performClick()
        waitForTag("random_visit_banner")
        SystemClock.sleep(1_000)
        assertEquals(resume, saved())

        // « Revenir à ma lecture » : retour au point de reprise, bandeau retiré.
        composeRule.onNodeWithTag("random_visit_return").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("random_visit_banner").fetchSemanticsNodes().isEmpty()
        }
        SystemClock.sleep(1_000)
        assertEquals(resume.first, saved().first)
        assertEquals(resume.second, saved().second)

        // « Lire à partir d'ici » : le passage tiré au hasard devient le point de reprise.
        // Le retour masque la barre (pour ne pas couvrir le texte) : un toucher au centre la rappelle.
        waitForTag("page_text")
        visiblePageNode().performTouchInput { click() }
        waitForTag("navigation_open")
        composeRule.onNodeWithTag("navigation_open").performClick()
        waitForTag("section_random")
        composeRule.onNodeWithTag("section_random").performClick()
        waitForTag("random_visit_banner")
        composeRule.onNodeWithTag("random_visit_keep").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("random_visit_banner").fetchSemanticsNodes().isEmpty()
        }
        // Une section sur 541 : la probabilité de retomber sur le point de départ est négligeable.
        composeRule.waitUntil(timeoutMillis = 30_000) { saved() != resume }
    }

    private fun assertTouchTarget(tag: String) {
        val bounds = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val minimumPixels = 48f * composeRule.density.density
        assertTrue("$tag width was ${bounds.width}px", bounds.width >= minimumPixels)
        assertTrue("$tag height was ${bounds.height}px", bounds.height >= minimumPixels)
    }
}

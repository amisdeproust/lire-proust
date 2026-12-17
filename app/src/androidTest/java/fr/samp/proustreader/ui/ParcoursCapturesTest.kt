package fr.samp.proustreader.ui

import fr.samp.proustreader.saveCapture
import androidx.compose.ui.test.isRoot
import fr.samp.proustreader.FailureCapture
import fr.samp.proustreader.printTree
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performImeAction
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.services.storage.TestStorage
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Parcours de contrôle visuel : chaque étape est vérifiée puis capturée. Les PNG sont déposés
 * dans le stockage de test et rapatriés par Gradle (connected_android_test_additional_output).
 */
class ParcoursCapturesTest {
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
    fun sommaireSectionsFiltreEtOuverture() {
        capture("01-lecture-debut")

        composeRule.onNodeWithTag("navigation_open").performClick()
        waitForTag("table_of_contents")
        assertTrue(
            composeRule.onAllNodesWithText("Section 001", substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
        capture("02-sommaire")

        composeRule.onNodeWithTag("navigation_filter").performTextInput("37")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Section 037", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        // Le filtre s'applique à la liste du sommaire ; la barre du lecteur, derrière,
        // peut légitimement afficher la section en cours (« Section 001 »).
        assertTrue(
            composeRule.onAllNodes(
                hasText("Section 001", substring = true) and hasAnyAncestor(hasTestTag("table_of_contents")),
            ).fetchSemanticsNodes().isEmpty(),
        )
        capture("03-sommaire-filtre-37")

        // Le clavier est fermé avant de toucher l'entrée : pendant son apparition, l'écran se
        // redimensionne et un toucher peut tomber à côté. Si le sommaire reste ouvert, on retouche.
        composeRule.onNodeWithTag("navigation_filter").performImeAction()
        repeat(3) {
            if (composeRule.onAllNodesWithTag("navigation_filter").fetchSemanticsNodes().isNotEmpty()) {
                composeRule.waitForIdle()
                composeRule.onAllNodes(
                    hasText("Section 037", substring = true) and hasAnyAncestor(hasTestTag("table_of_contents")),
                )[0].performClick()
                runCatching {
                    composeRule.waitUntil(timeoutMillis = 5_000) {
                        composeRule.onAllNodesWithTag("navigation_filter").fetchSemanticsNodes().isEmpty()
                    }
                }
            }
        }
        waitForTag("page_text")
        composeRule.waitUntil(timeoutMillis = 30_000) {
            pageText().contains("C’est ainsi que je restais souvent jusqu’au matin")
        }
        capture("04-lecture-section-037")
    }

    @Test
    fun sommaireDuDernierTomeEtCredits() {
        composeRule.onNodeWithTag("navigation_open").performClick()
        composeRule.onNodeWithTag("volume_selector").performClick()
        waitForTag("volume_option_temps-retrouve")
        composeRule.onNodeWithTag("volume_option_temps-retrouve").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Section 541", substring = true).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Tansonville", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        capture("05-sommaire-temps-retrouve")

        composeRule.onNodeWithTag("credits_open").performClick()
        waitForTag("credits_screen")
        composeRule.onNodeWithTag("credits_list").performScrollToNode(hasTestTag("credits_notice"))
        capture("06-credits-notice")
        composeRule.onNodeWithTag("credits_list").performScrollToNode(hasTestTag("credits_corpus_version"))
        capture("07-credits-revisions")
    }

    private fun capture(name: String) = composeRule.saveCapture(name)

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun pageText(): String {
        composeRule.waitForIdle()
        val pages = composeRule.onAllNodesWithTag("page_text")
        val visible = (0 until pages.fetchSemanticsNodes().size)
            .map { pages[it] }
            .firstOrNull { it.isDisplayed() }
            ?: return ""
        return visible.fetchSemanticsNode().config[SemanticsProperties.Text].joinToString(separator = "") { it.text }
    }
}

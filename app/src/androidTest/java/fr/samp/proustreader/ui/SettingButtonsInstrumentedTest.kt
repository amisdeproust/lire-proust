package fr.samp.proustreader.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import fr.samp.proustreader.data.ReaderAmbiance
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Les boutons des réglages gardent leur libellé entier sur une ligne, quelle que soit la taille des caractères. */
class SettingButtonsInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun labelsAreNeverCutWhateverTheFontScale() {
        var scale by mutableFloatStateOf(1f)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = scale)) {
                ProustTheme {
                    // Largeur d'un téléphone de 320 dp, marges du panneau déduites.
                    Column(Modifier.width(280.dp)) {
                        AmbianceButtons(ReaderAmbiance.Ivory) {}
                        TypographyProfileButtons {}
                    }
                }
            }
        }
        listOf(1f, 1.15f, 1.3f, 1.5f, 2f).forEach { fontScale ->
            composeRule.runOnIdle { scale = fontScale }
            composeRule.waitForIdle()
            listOf("Ivoire", "Sépia", "Nuit", "Système", "Littéraire", "Accessible", "Compact").forEach { label ->
                val layout = textLayout(label)
                assertEquals("« $label » est coupé à $fontScale.", 1, layout.lineCount)
                assertFalse("« $label » est tronqué en hauteur à $fontScale.", layout.didOverflowHeight)
                // hasVisualOverflow compare la largeur affichée à celle dont disposait le paragraphe, plus grande
                // que le libellé : c'est la largeur du texte lui-même qu'il faut comparer.
                val textWidth = layout.multiParagraph.intrinsics.maxIntrinsicWidth
                assertTrue(
                    "« $label » déborde à $fontScale : $textWidth px pour ${layout.size.width}.",
                    textWidth <= layout.size.width + 1f,
                )
            }
            if (fontScale == 1f) {
                assertEquals("Les ambiances restent sur une rangée.", top("Ivoire"), top("Système"), 1f)
                assertEquals("Les profils restent sur une rangée.", top("Littéraire"), top("Compact"), 1f)
            }
        }
    }

    private fun top(label: String) =
        composeRule.onNodeWithText(label, useUnmergedTree = true).getUnclippedBoundsInRoot().top.value

    private fun textLayout(label: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val node = composeRule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
        composeRule.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results) }
        return results.single()
    }
}

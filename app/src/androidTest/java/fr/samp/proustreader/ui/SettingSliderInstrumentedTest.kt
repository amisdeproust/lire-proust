package fr.samp.proustreader.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** En très grands caractères, la valeur d'un réglage reste entière à côté d'un libellé long (retour du 29/12/2026). */
class SettingSliderInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun longLabelsLeaveRoomForTheirValueAtDoubleFontScale() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                ProustTheme {
                    // Largeur d'un téléphone de 320 dp, marges du panneau déduites.
                    Column(Modifier.width(280.dp).testTag("panel")) {
                        SettingSlider("Entre les paragraphes", 36f, 0f..36f, "36 dp") {}
                        SettingSlider("Retrait de première ligne", 1.8f, 0f..1.8f, "1,8 em") {}
                    }
                }
            }
        }
        val panel = composeRule.onNodeWithTag("panel").getUnclippedBoundsInRoot()
        listOf("Entre les paragraphes" to "36 dp", "Retrait de première ligne" to "1,8 em").forEach { (label, value) ->
            val labelBounds = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()
            val valueBounds = composeRule.onNodeWithText(value).getUnclippedBoundsInRoot()
            assertTrue("« $value » recouvre son libellé.", valueBounds.left >= labelBounds.right)
            assertTrue("« $value » sort du panneau.", valueBounds.right <= panel.right)
            assertTrue("« $value » est écrasé.", valueBounds.right - valueBounds.left > 40.dp)
        }
    }
}

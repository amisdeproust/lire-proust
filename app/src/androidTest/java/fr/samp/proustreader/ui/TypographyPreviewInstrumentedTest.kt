package fr.samp.proustreader.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import fr.samp.proustreader.data.TypographySettings
import fr.samp.proustreader.ui.theme.ProustTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** La phrase d'exemple des réglages suit la marge choisie, comme la page (T7-06, retour du 30/12/2026). */
class TypographyPreviewInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun previewFollowsTheChosenMargin() {
        var settings by mutableStateOf(TypographySettings(horizontalMarginDp = 12f))
        composeRule.setContent {
            ProustTheme {
                Column(Modifier.width(280.dp)) { TypographyPreview(settings) }
            }
        }
        listOf(12f, 24f, 56f).forEach { margin ->
            composeRule.runOnIdle { settings = settings.copy(horizontalMarginDp = margin) }
            composeRule.waitForIdle()
            val frame = composeRule.onNodeWithTag("typography_preview").getUnclippedBoundsInRoot()
            val text = composeRule.onNodeWithTag("typography_preview_text", useUnmergedTree = true)
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertEquals("Marge de $margin dp", margin, (text.left - frame.left).value, 1f)
        }
    }
}

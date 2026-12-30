package fr.samp.proustreader.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Des vers ouverts depuis la recherche, donc à partir de leur premier mot, restent sur des lignes voisines. */
class VersePageInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aPageStartingInsideAVerseAddsNoBlankLine() {
        lateinit var measurer: TextMeasurer
        composeRule.setContent { measurer = rememberTextMeasurer() }
        composeRule.waitForIdle()
        val verses = AnnotatedString("« Archers, faites bonne garde !\nVeillez sans trêve et sans bruit ; »")

        listOf(0.sp, 24.sp).forEach { indent ->
            val style = TextStyle(fontSize = 20.sp, textIndent = TextIndent(firstLine = indent))
            val page = pageText(verses, 2, verses.length, style.hasFirstLineIndent())
            val lines = measurer.measure(page, style).lineCount
            assertEquals("Retrait $indent : une ligne par vers", 2, lines)
        }
    }
}

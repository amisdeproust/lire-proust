package fr.samp.proustreader.ui

import androidx.compose.ui.text.AnnotatedString
import fr.samp.proustreader.data.Passage
import fr.samp.proustreader.data.SOFT_HYPHEN
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Les tirets conditionnels ajoutés à l'affichage (iOS) ne déplacent pas les ancrages. */
class SoftHyphenationDocumentTest {
    private val text = "Longtemps, je me suis couché de bonne heure. Parfois, à peine ma bougie éteinte, " +
        "mes yeux se fermaient si vite que je n’avais pas le temps de me dire : « Je m’endors. »"
    private val passages = listOf(
        Passage(1, "p1", "v1", 1, "paragraph", null, "Premier paragraphe incompréhensible."),
        Passage(2, "p2", "v1", 2, "paragraph", null, text),
    )

    @Test
    fun lePointDeRepriseResteLeMemeCaractere() {
        val focus = text.indexOf("bougie")
        val plain = buildReaderDocument(passages, focusOrdinal = 2, bodyFontSizeSp = 18f, focusCharacterOffset = focus)
        val hyphenated = buildReaderDocument(
            passages, focusOrdinal = 2, bodyFontSizeSp = 18f, focusCharacterOffset = focus, softHyphenation = true,
        )
        assertTrue(hyphenated.text.text.contains(SOFT_HYPHEN))
        assertEquals(plain.text.text, hyphenated.text.text.replace(SOFT_HYPHEN.toString(), ""))
        assertEquals("bou", hyphenated.text.text.substring(hyphenated.focusOffset, hyphenated.focusOffset + 3))

        val page = MeasuredPage(
            text = AnnotatedString(""),
            startOffset = hyphenated.focusOffset,
            endOffset = hyphenated.text.length,
        )
        val position = readerPositionForPage(hyphenated, page, windowCharacterOffset = 0, volumeCharacterCount = 1000)
        assertEquals(2, position.anchor.ordinal)
        assertEquals(focus, position.anchor.characterOffset)
        assertEquals(text.length, position.endAnchor.characterOffset)
    }
}

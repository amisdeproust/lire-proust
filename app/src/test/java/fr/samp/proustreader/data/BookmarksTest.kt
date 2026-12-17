package fr.samp.proustreader.data

import fr.samp.proustreader.ui.romanNumeral
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarksTest {
    @Test
    fun anchorRangeIsHalfOpenAndLimitedToTheVolume() {
        val start = TextAnchor("swann", 10, 200)
        val end = TextAnchor("swann", 12, 0)
        assertTrue(TextAnchor("swann", 10, 200).isInRange(start, end))
        assertTrue(TextAnchor("swann", 11, 0).isInRange(start, end))
        assertFalse(TextAnchor("swann", 10, 199).isInRange(start, end))
        assertFalse(TextAnchor("swann", 12, 0).isInRange(start, end))
        assertFalse(TextAnchor("guermantes", 11, 0).isInRange(start, end))
    }

    @Test
    fun clientIdFollowsTheSiteConstraint() {
        val id = bookmarkClientId(TextAnchor("albertine-disparue", 1234, 56789))
        assertEquals("b:albertine-disparue:1234:56789", id)
        assertTrue(id.matches(Regex("^[A-Za-z0-9._:-]{1,64}$")))
        assertTrue(bookmarkClientId(TextAnchor("é t", 0, 0)).matches(Regex("^[A-Za-z0-9._:-]{1,64}$")))
    }

    @Test
    fun incipitStartsAtTheAnchorAndCutsAtAWord() {
        val text = "Longtemps, je me suis couché de bonne heure. Parfois, à peine ma bougie éteinte, mes yeux se fermaient si vite que je n’avais pas le temps de me dire : « Je m’endors. »"
        val incipit = bookmarkIncipit(text, characterOffset = text.indexOf("Parfois"), maxLength = 40)
        assertTrue(incipit, incipit.startsWith("Parfois, à peine"))
        assertTrue(incipit.endsWith("…"))
        assertTrue(incipit.length <= 41)
        assertFalse(incipit.contains("  "))
    }

    @Test
    fun incipitKeepsNonBreakingSpacesAndCollapsesOrdinaryBlanks() {
        assertEquals("« Je m’endors » dit-il", bookmarkIncipit("« Je m’endors »\n\n  dit-il".replaceFirst(" ", " "), 0))
    }

    @Test
    fun incipitNeverSplitsASurrogatePair() {
        val text = "a".repeat(9) + "𝔄" + " suite"
        val incipit = bookmarkIncipit(text, 0, maxLength = 10)
        assertFalse(incipit.dropLast(1).last().isHighSurrogate())
    }

    @Test
    fun bookmarksAreListedInReadingOrder() {
        fun bookmark(position: Int, ordinal: Int, offset: Int) = Bookmark(
            clientId = "$position-$ordinal-$offset",
            anchor = TextAnchor("v$position", ordinal, offset),
            volumePosition = position,
            volumeTitle = "",
            sectionId = null,
            sectionNumber = null,
            paragraphId = null,
            heading = null,
            incipit = "",
            savedAt = "",
            updatedAt = "",
        )
        val ordered = listOf(bookmark(3, 1, 0), bookmark(1, 5, 10), bookmark(1, 5, 2), bookmark(1, 2, 0)).inReadingOrder()
        assertEquals(listOf("1-2-0", "1-5-2", "1-5-10", "3-1-0"), ordered.map { it.clientId })
    }

    @Test
    fun volumeNumbersAreRoman() {
        assertEquals(listOf("I", "II", "III", "IV", "V", "VI", "VII"), (1..7).map(::romanNumeral))
    }
}

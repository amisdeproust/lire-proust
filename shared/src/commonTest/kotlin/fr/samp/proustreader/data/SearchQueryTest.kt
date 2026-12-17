package fr.samp.proustreader.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SearchQueryTest {
    @Test
    fun wordsBecomeQuotedPrefixExpressions() {
        assertEquals("\"madeleine*\"", SearchQuery.ftsQuery("madeleine", exactPhrase = false))
        assertEquals("\"l eglise*\" \"saint loup*\"", SearchQuery.ftsQuery("l’église  Saint-Loup", exactPhrase = false))
    }

    @Test
    fun exactPhraseIsOneExpressionWithoutPrefix() {
        assertEquals("\"bonne heure\"", SearchQuery.ftsQuery(" bonne   heure ", exactPhrase = true))
        assertEquals("\"je m endors\"", SearchQuery.ftsQuery("« Je m'endors »", exactPhrase = true))
    }

    @Test
    fun operatorsAndPunctuationCannotBreakTheQuery() {
        assertEquals("\"swann*\" \"or*\" \"odette*\"", SearchQuery.ftsQuery("Swann OR Odette", exactPhrase = false))
        assertEquals("\"near 3*\"", SearchQuery.ftsQuery("NEAR/3", exactPhrase = false))
        assertEquals("\"swann*\" \"odette*\"", SearchQuery.ftsQuery("Swann - \"Odette\" (*)", exactPhrase = false))
        listOf("", "   ", "-", "\"", "'", "*", "« »", "— …", "()").forEach { raw ->
            assertNull(SearchQuery.ftsQuery(raw, exactPhrase = false), "« $raw » ne contient aucun mot")
            assertNull(SearchQuery.ftsQuery(raw, exactPhrase = true), "« $raw » ne contient aucun mot")
        }
    }

    @Test
    fun foldingKeepsPositions() {
        val text = "À l’Église, Œuvre »"
        assertEquals(text.length, SearchQuery.fold(text).length)
        assertEquals("a l'eglise, œuvre »", SearchQuery.fold(text))
    }

    @Test
    fun matchOffsetIgnoresAccentsCaseAndApostropheForm() {
        val text = "Il entra dans l’église de Combray ; l'Église était froide."
        assertEquals(text.indexOf("l’église"), SearchQuery.matchOffset(text, "l'eglise", exactPhrase = false))
        assertEquals(text.indexOf("église"), SearchQuery.matchOffset(text, "EGLISE", exactPhrase = false))
        assertEquals(text.indexOf("église de"), SearchQuery.matchOffset(text, "eglise de", exactPhrase = true))
    }

    @Test
    fun matchOffsetPrefersTheStartOfAWord() {
        val text = "Une dame de Combray, et puis madame Verdurin."
        assertEquals(text.indexOf("dame"), SearchQuery.matchOffset(text, "dame", exactPhrase = false))
        val inside = "Le salon de madame Verdurin."
        assertEquals(inside.indexOf("dame"), SearchQuery.matchOffset(inside, "dame", exactPhrase = false))
    }

    @Test
    fun matchOffsetHandlesNonBreakingSpacesInPhrases() {
        val text = "Il dit : « Je m’endors »."
        assertEquals(text.indexOf("Je"), SearchQuery.matchOffset(text, "je m'endors", exactPhrase = true))
        assertEquals(0, SearchQuery.matchOffset(text, "introuvable", exactPhrase = false))
    }

    @Test
    fun matchRangeCoversTheWholeWordForAPrefixAndThePhraseWhenExact() {
        val text = "Elle envoya chercher un de ces gâteaux appelés Petites Madeleines."
        val prefix = SearchQuery.matchRange(text, "madel", exactPhrase = false)!!
        assertEquals("Madeleines", text.substring(prefix.first, prefix.last + 1))
        val phrase = SearchQuery.matchRange(text, "petites madeleines", exactPhrase = true)!!
        assertEquals("Petites Madeleines", text.substring(phrase.first, phrase.last + 1))
        assertNull(SearchQuery.matchRange(text, "Swann", exactPhrase = false))
    }
}

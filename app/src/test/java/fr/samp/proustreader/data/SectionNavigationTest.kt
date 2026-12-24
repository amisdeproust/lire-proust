package fr.samp.proustreader.data

import fr.samp.proustreader.ui.filterNavigationEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionNavigationTest {
    @Test
    fun readingTimeFollowsTheWebsiteRule() {
        // lireproust.fr : max(1, arrondi(mots / 220)) minutes.
        assertEquals(1, readingMinutes(50))
        assertEquals(10, readingMinutes(2215))
        assertEquals(9, readingMinutes(1979))
    }

    @Test
    fun sectionTitleCarriesNumberLengthAndIncipit() {
        val title = sectionTitle(
            displayNumber = "001",
            wordCount = 2215,
            incipit = "Longtemps, je me suis couché de bonne heure. Parfois, à peine ma bougie éteinte, mes yeux se fermaient si vite",
        )
        assertTrue(title, title.startsWith("Section 001 · 2 215 mots · 10 min — Longtemps, je me suis couché"))
        assertTrue(title, title.endsWith("…"))
        // Le séparateur ajouté est le premier « — » : le sommaire s'en sert pour séparer en-tête et incipit.
        assertEquals("Section 001 · 2 215 mots · 10 min", title.substringBefore(" — "))
    }

    @Test
    fun filterMatchesNumberTitleAndFirstWordsWithoutAccents() {
        val entries = listOf(
            entry("Deuxième partie — Un amour de Swann", level = 1),
            entry(sectionTitle("037", 1800, "Pour faire partie du « petit noyau »"), level = 3),
            entry(sectionTitle("038", 1900, "Swann était allé chez les Verdurin"), level = 3),
        )

        assertEquals(entries, filterNavigationEntries(entries, "  "))
        assertEquals(listOf(entries[1]), filterNavigationEntries(entries, "37"))
        assertEquals(listOf(entries[1]), filterNavigationEntries(entries, "037"))
        assertEquals(listOf(entries[0]), filterNavigationEntries(entries, "deuxieme"))
        assertEquals(listOf(entries[2]), filterNavigationEntries(entries, "VERDURIN"))
        assertEquals(emptyList<TableOfContentsEntry>(), filterNavigationEntries(entries, "Guermantes"))
    }

    @Test
    fun aNumberAloneOnlyFindsTheSectionWithThatNumber() {
        // Retour de test du 21/12/2026 : « 87 » proposait aussi les sections de 1 870 ou 2 187 mots.
        val entries = listOf(
            entry(sectionTitle("012", 2187, "Il y avait déjà bien des années"), level = 3),
            entry(sectionTitle("087", 1500, "Mais quand je fus de retour"), level = 3),
            entry(sectionTitle("140", 1870, "En 1887, dit-il"), level = 3),
        )

        assertEquals(listOf(entries[1]), filterNavigationEntries(entries, "87"))
        assertEquals(listOf(entries[1]), filterNavigationEntries(entries, "087"))
        // Sans section de ce numéro, le filtre cherche le nombre dans les titres et premiers mots.
        assertEquals(listOf(entries[2]), filterNavigationEntries(entries, "1887"))
    }

    private fun entry(title: String, level: Int) = TableOfContentsEntry(
        volumeId = "swann",
        ordinal = title.length,
        title = title,
        level = level,
    )
}

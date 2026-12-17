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

    private fun entry(title: String, level: Int) = TableOfContentsEntry(
        volumeId = "swann",
        ordinal = title.length,
        title = title,
        level = level,
    )
}

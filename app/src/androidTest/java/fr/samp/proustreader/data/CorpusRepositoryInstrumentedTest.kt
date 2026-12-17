package fr.samp.proustreader.data

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CorpusRepositoryInstrumentedTest {
    private val repository by lazy {
        CorpusRepository(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @Test
    fun bundledCorpusContainsAllSevenVolumes() {
        val volumes = repository.loadVolumes()

        assertEquals(7, volumes.size)
        assertEquals((1..7).toList(), volumes.map(Volume::position))
        assertTrue(volumes.all { it.blockCount > 0 && it.characterCount > 0 })
    }

    @Test
    fun offlineSearchFindsMadeleineAndLoadsItsWindow() {
        val results = repository.search("madeleine")

        assertTrue(results.isNotEmpty())
        val result = results.first()
        val window = repository.loadWindow(result.passage.volumeId, result.passage.ordinal)
        assertTrue(window.any { it.ordinal == result.passage.ordinal })
        assertTrue("The paginated window must stay bounded", window.size <= 5)
        assertTrue(result.matchCharacterOffset >= 0)
        assertTrue(
            result.passage.text.substring(result.matchCharacterOffset)
                .startsWith("madeleine", ignoreCase = true),
        )
    }

    @Test
    fun searchSupportsVolumeAndExactPhraseFilters() {
        val firstVolume = repository.loadVolumes().first()

        val volumeResults = repository.search(
            rawQuery = "madeleine",
            volumeId = firstVolume.id,
        )
        val exactResults = repository.search(
            rawQuery = "bonne heure",
            volumeId = firstVolume.id,
            exactPhrase = true,
        )

        assertTrue(volumeResults.isNotEmpty())
        assertTrue(volumeResults.all { it.passage.volumeId == firstVolume.id })
        assertTrue(exactResults.isNotEmpty())
        assertTrue(exactResults.all { it.passage.text.contains("bonne heure", ignoreCase = true) })
    }

    @Test
    fun fullVolumeAndTableOfContentsAreNavigable() {
        val firstVolume = repository.loadVolumes().first()

        val passages = repository.loadPassages(firstVolume.id)
        val contents = repository.loadTableOfContents(firstVolume.id)

        assertEquals(firstVolume.blockCount, passages.size)
        assertTrue(contents.isNotEmpty())
        assertTrue(contents.any { it.title.contains("COMBRAY", ignoreCase = true) })
        assertTrue(contents.any { it.title.contains("UN AMOUR DE SWANN", ignoreCase = true) })
        assertTrue(contents.any { it.title.contains("NOMS DE PAYS", ignoreCase = true) })
        assertTrue(contents.zipWithNext().all { (before, after) -> before.ordinal < after.ordinal })
        assertTrue(contents.all { entry -> passages.any { it.ordinal == entry.ordinal && it.blockType == "heading" } })
    }

    @Test
    fun editorialDivisionsMissingFromTheConsolidatedHtmlAreRestored() {
        val youngGirls = repository.loadTableOfContents("jeunes-filles")
        val guermantes = repository.loadTableOfContents("guermantes")

        assertEquals(
            listOf(
                "Première partie — Autour de Mme Swann",
                "Deuxième partie — Noms de pays : le pays",
            ),
            youngGirls.map { it.title },
        )
        assertEquals(321, youngGirls.last().ordinal)
        assertEquals(2, guermantes.count { it.level == 1 })
        assertEquals(418, guermantes.first { it.title == "Deuxième partie" }.ordinal)
        assertEquals(
            listOf("Chapitre premier", "Chapitre deuxième"),
            guermantes.filter { it.level == 2 }.map { it.title.substringBefore(" —") },
        )
        assertTrue(guermantes.none { it.title.contains("Troisième partie", ignoreCase = true) })
    }

    @Test
    fun everyVolumeUsesTheVerifiedEditorialStructure() {
        val expectedEntryCounts = mapOf(
            "swann" to 5,
            "jeunes-filles" to 2,
            "guermantes" to 4,
            "sodome-gomorrhe" to 6,
            "prisonniere" to 3,
            "albertine-disparue" to 4,
            "temps-retrouve" to 3,
        )

        expectedEntryCounts.forEach { (volumeId, count) ->
            val contents = repository.loadTableOfContents(volumeId)
            assertEquals("Unexpected table of contents for $volumeId", count, contents.size)
            assertTrue(contents.zipWithNext().all { (before, after) ->
                before.ordinal < after.ordinal ||
                    (before.ordinal == after.ordinal && before.level < after.level)
            })
            assertTrue(contents.all { it.volumeCharacterOffset >= 0 })
        }

        val sodome = repository.loadTableOfContents("sodome-gomorrhe")
        assertTrue(sodome.first().title.contains("Première apparition des hommes-femmes"))
        assertTrue(sodome.any { it.title.contains("Les mystères d’Albertine") })
        assertTrue(sodome.none { it.title.contains("[1]") })
    }

    @Test
    fun corpusFollowsLireproustIdentifiersAndProvenance() {
        // Même identifiant de paragraphe que sur lireproust.fr (#tome=1&section=t1-s001&paragraphe=t1-p0002).
        val ordinal = repository.ordinalOfParagraph("swann", "t1-p0002")
        assertTrue(ordinal != null)
        val passage = repository.loadPassages("swann").first { it.ordinal == ordinal }
        assertTrue(passage.text.startsWith("Longtemps, je me suis couché de bonne heure."))

        val info = repository.loadCorpusInfo()
        assertTrue(info.version.startsWith("site-"))
        assertEquals(7, info.sources.size)
        assertTrue(info.sources.all { it.revisionId > 0 && it.license.startsWith("CC BY-SA") })
        assertTrue(info.notice.contains("NOTICE DE PROVENANCE"))
    }

    @Test
    fun sectionNavigationCrossesVolumesAndRandomCoversTheWholeWork() {
        assertEquals(541, repository.sectionCount())

        // Depuis le début de Swann : la section suivante est la 002, il n'y a pas de précédente.
        assertEquals(null, repository.neighbourSection("swann", 0, -1))
        assertEquals("t1-s002", repository.neighbourSection("swann", 0, 1)?.sectionId)

        // Dernière section de Swann -> première section des Jeunes filles, et retour.
        val lastSwann = repository.loadSections("swann").last()
        val firstYoungGirls = repository.neighbourSection("swann", lastSwann.ordinal, 1)
        assertEquals("jeunes-filles", firstYoungGirls?.volumeId)
        assertEquals(1, repository.loadSections("jeunes-filles").indexOfFirst { it.sectionId == firstYoungGirls?.sectionId } + 1)
        val back = repository.neighbourSection("jeunes-filles", firstYoungGirls!!.ordinal, -1)
        assertEquals(lastSwann.sectionId, back?.sectionId)
        assertEquals(lastSwann.ordinal, back?.ordinal)

        // Fin de l'œuvre.
        val lastSection = repository.sectionByNumber(541)
        assertEquals("temps-retrouve", lastSection?.volumeId)
        assertEquals(null, repository.neighbourSection("temps-retrouve", lastSection!!.ordinal, 1))

        // Tirage uniforme parmi les 541 sections : un générateur déterministe couvre plusieurs tomes.
        val random = kotlin.random.Random(1871)
        val drawn = (1..60).mapNotNull { repository.randomSection(random) }
        assertEquals(60, drawn.size)
        assertTrue(drawn.map { it.volumeId }.toSet().size >= 5)
    }

    @Test
    fun punctuationOperatorsAndAccentsNeverBreakTheSearch() {
        listOf(
            "-", "\"", "'", "*", "(", ")", "OR", "AND", "NOT", "NEAR/3", "Swann - Odette",
            "« Je m’endors »", "l'église", "Saint-Loup", "aujourd’hui", "c'est-à-dire", "^swann", ":",
        ).forEach { raw ->
            repository.search(raw)
            repository.search(raw, exactPhrase = true)
        }
        val unaccented = repository.search("eglise")
        val accented = repository.search("église")
        assertTrue(unaccented.isNotEmpty())
        assertEquals(accented.map { it.passage.rowId }, unaccented.map { it.passage.rowId })
        // L'occurrence est repérée malgré l'accent absent de la saisie.
        val first = unaccented.first()
        assertTrue(
            first.passage.text.substring(first.matchCharacterOffset).startsWith("église", ignoreCase = true) ||
                first.passage.text.substring(first.matchCharacterOffset).startsWith("eglise", ignoreCase = true),
        )
        val apostrophe = repository.search("l'église", exactPhrase = true)
        assertTrue(apostrophe.isNotEmpty())
        assertTrue(
            apostrophe.first().passage.text.substring(apostrophe.first().matchCharacterOffset)
                .startsWith("l’église", ignoreCase = true),
        )
    }
}

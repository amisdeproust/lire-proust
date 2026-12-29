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
        assertTrue("The paginated window must stay bounded", window.size <= 60)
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
        assertEquals(
            repository.ordinalOfParagraph("guermantes", "t3-p0418")!! - 1,
            guermantes.first { it.title == "Deuxième partie" }.ordinal,
        )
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
            "sodome-gomorrhe" to 7,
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

    /** Vers cités par Proust, perdus à l'import et rétablis (retour de test du 29/12/2026). */
    @Test
    fun quotedVersesFollowTheSentenceThatAnnouncesThem() {
        listOf(
            Triple("swann", "t1-p0168", "Archers, faites bonne garde"),
            Triple("swann", "t1-p0169", "De ce timide Israélite"),
            Triple("swann", "t1-p0170", "Champs paternels, Hébron, douce vallée"),
            Triple("swann", "t1-p0171", "Oui je suis de la race élue"),
            Triple("swann", "t1-p0231", "Le bonheur des méchants comme un torrent s’écoule"),
            Triple("swann", "t1-p0251", "Les bois sont déjà noirs, le ciel est encor bleu"),
            Triple("swann", "t1-p0257", "Qui du cul d’un chien s’amourose"),
            Triple("jeunes-filles", "t2-p0740", "Ils sont partis les rois des nefs éperonnées"),
            Triple("guermantes", "t3-p1175", "Et s’il n’en reste qu’un, je serai celui-là"),
            Triple("guermantes", "t3-p1176", "Grâce aux dieux mon malheur passe mon espérance"),
        ).forEach { (volumeId, paragraphId, verse) ->
            val ordinal = repository.ordinalOfParagraph(volumeId, paragraphId)!!
            val next = repository.loadWindow(volumeId, ordinal + 1).first()
            assertTrue("$paragraphId est suivi de « ${next.text.take(60)} »", next.text.contains(verse))
            assertTrue(
                "« $verse » est introuvable par la recherche",
                repository.search(verse, exactPhrase = true).any { it.passage.stableId == next.stableId },
            )
        }
    }

    /** Position et signets d'avant les passages rétablis : l'ancien numéro mène au même texte. */
    @Test
    fun ordinalsOfThePreviousCorpusStillLeadToTheSameParagraph() {
        assertEquals(CORPUS_LAYOUT, repository.corpusLayout())
        // Ancien corpus : dédicace, deux titres, puis « Longtemps… » ; t1-p1007 fermait le volume.
        assertEquals(repository.ordinalOfParagraph("swann", "t1-p0001"), repository.ordinalFromLayout("swann", 0, 0))
        assertEquals(repository.ordinalOfParagraph("swann", "t1-p0002"), repository.ordinalFromLayout("swann", 3, 0))
        assertEquals(repository.ordinalOfParagraph("swann", "t1-p1007"), repository.ordinalFromLayout("swann", 1011, 0))
        assertEquals(null, repository.ordinalFromLayout("swann", 1012, 0))
        // Un corpus déjà à jour n'est pas décalé.
        assertEquals(200, repository.ordinalFromLayout("swann", 200, CORPUS_LAYOUT))
    }

    /** Une suite de vers ou de répliques très courtes ne doit pas donner une page à moitié vide. */
    @Test
    fun windowsOfShortPassagesStillHoldEnoughTextForAPage() {
        val volumes = repository.loadVolumes()
        volumes.forEach { volume ->
            repository.loadPassages(volume.id).filter { it.text.length < 40 }.forEach { passage ->
                val window = repository.loadWindow(volume.id, passage.ordinal)
                assertTrue(
                    "${passage.stableId} : fenêtre trop courte",
                    window.sumOf { it.text.length } >= 6_000 || window.last().ordinal == volume.blockCount - 1 || window.size == 60,
                )
            }
        }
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

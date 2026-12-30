package fr.samp.proustreader.ui

import androidx.compose.ui.text.AnnotatedString
import fr.samp.proustreader.data.Passage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationTest {
    @Test
    fun breakPrefersWhitespaceNearProposedEnd() {
        val text = "Longtemps je me suis couché de bonne heure."
        assertEquals(16, findNaturalBreak(text, 0, 20))
    }

    @Test
    fun breakKeepsProposedEndWhenNoWhitespaceIsClose() {
        val text = "abcdefghijklmnopqrstuv"
        assertEquals(20, findNaturalBreak(text, 0, 20))
    }

    @Test
    fun readerDocumentKeepsTheRequestedPassageOffset() {
        val passages = listOf(
            passage(10, "Avant"),
            passage(11, "Passage recherché"),
            passage(12, "Après"),
        )

        val document = buildReaderDocument(passages, focusOrdinal = 11, bodyFontSizeSp = 20f)

        assertEquals("Avant\n\nPassage recherché\n\nAprès", document.text.text)
        assertEquals(document.text.text.indexOf("Passage recherché"), document.focusOffset)
    }

    @Test
    fun readerDocumentKeepsTheCharacterOffsetInsideThePassage() {
        val passages = listOf(passage(11, "Passage recherché"))

        val document = buildReaderDocument(
            passages = passages,
            focusOrdinal = 11,
            bodyFontSizeSp = 20f,
            focusCharacterOffset = 8,
        )

        assertEquals(8, document.focusOffset)
    }

    @Test
    fun goingBackToATitleLoadsTheWholeTitlePage() {
        val opening = listOf(
            passage(0, "À MONSIEUR GASTON CALMETTE"),
            passage(1, "PREMIÈRE PARTIE — COMBRAY"),
            passage(2, "I"),
            passage(3, "Longtemps, je me suis couché de bonne heure."),
        )

        assertEquals(0, titleRunStart(opening, focusOrdinal = 2))
        assertEquals(0, titleRunStart(opening, focusOrdinal = 0))
        // Un paragraphe n'est pas un titre : la fenêtre commence avec lui, comme avant.
        assertEquals(3, titleRunStart(opening, focusOrdinal = 3))
        assertEquals(8, titleRunStart(emptyList(), focusOrdinal = 8))
        // La suite de la dédicace, rétablie, fait partie de la même page.
        val whole = listOf(
            passage(0, "À MONSIEUR GASTON CALMETTE"),
            passage(1, "Comme un témoignage de profonde\net affectueuse reconnaissance.", blockType = "dedication"),
            passage(2, "Marcel Proust", blockType = "dedication"),
            passage(3, "Première partie — Combray", blockType = "heading"),
            passage(4, "I", blockType = "heading"),
            passage(5, "Longtemps, je me suis couché de bonne heure."),
        )
        assertEquals(0, titleRunStart(whole, focusOrdinal = 4))
    }

    @Test
    fun passageEndFocusPointsAfterTheLastCharacterNotOnIt() {
        // Retour à la page précédente depuis la première page d'une fenêtre (A1, A4 du
        // retour de test du 20/12/2026) : la page doit finir avec le passage, point final
        // compris, et non laisser son dernier caractère seul en haut de la page suivante.
        val passages = listOf(
            passage(0, "À MONSIEUR GASTON CALMETTE"),
            passage(1, "Longtemps, je me suis couché de bonne heure."),
        )

        val document = buildReaderDocument(
            passages = passages,
            focusOrdinal = 0,
            bodyFontSizeSp = 20f,
            focusCharacterOffset = PASSAGE_END_OFFSET,
        )

        assertTrue(document.focusAtPassageEnd)
        assertEquals("À Monsieur Gaston Calmette".length, document.focusOffset)
        assertEquals(document.passageRanges[0].endOffset, document.focusOffset)
    }

    @Test
    fun aPageStartingInsideAParagraphHasNoFirstLineIndent() {
        val text = AnnotatedString("Longtemps, je me suis couché de bonne heure.\n\nParfois, à peine ma bougie éteinte.")
        val inside = pageText(text, text.text.indexOf("je me"), text.length, indented = true)
        assertEquals(
            androidx.compose.ui.text.style.TextIndent.None,
            inside.paragraphStyles.single().item.textIndent,
        )
        assertEquals(0, inside.paragraphStyles.single().start)
        assertEquals(inside.text.indexOf('\n'), inside.paragraphStyles.single().end)
        // Au début d'un paragraphe, le retrait du style de lecture s'applique normalement.
        assertTrue(pageText(text, 0, text.length, indented = true).paragraphStyles.isEmpty())
        assertTrue(pageText(text, text.text.indexOf("Parfois"), text.length, indented = true).paragraphStyles.isEmpty())
        // Sans retrait réglé, rien à retirer : aucun style, donc aucune ligne vide ajoutée.
        assertTrue(pageText(text, text.text.indexOf("je me"), text.length, indented = false).paragraphStyles.isEmpty())
    }

    @Test
    fun openingDedicationUsesItsOwnParatextStyle() {
        val dedication = passage(0, "À MONSIEUR GASTON CALMETTE")

        assertTrue(dedication.isDedication())
        assertTrue(dedication.isDisplayHeading())
        assertEquals("À Monsieur Gaston Calmette", formatDedication(dedication.text))
    }

    @Test
    fun pageLookupFindsThePageContainingTheFocusOffset() {
        val pages = listOf(
            MeasuredPage(androidx.compose.ui.text.AnnotatedString("première"), 0, 10),
            MeasuredPage(androidx.compose.ui.text.AnnotatedString("deuxième"), 12, 24),
            MeasuredPage(androidx.compose.ui.text.AnnotatedString("troisième"), 26, 40),
        )

        assertEquals(1, findPageIndexForOffset(pages, 18))
    }

    @Test
    fun volumeProgressUsesTheRealCharacterOffset() {
        val document = buildReaderDocument(
            passages = listOf(
                passage(100, "Premier bloc"),
                passage(101, "Deuxième bloc"),
            ),
            focusOrdinal = 100,
            bodyFontSizeSp = 20f,
        )

        val progress = volumeProgressForOffset(
            document = document,
            offset = document.passageRanges.first().startOffset,
            windowCharacterOffset = 10_000,
            volumeCharacterCount = 100_000,
        )

        assertTrue(progress in 0.099f..0.101f)
    }

    @Test
    fun visiblePageProducesItsRealTextAnchor() {
        val document = buildReaderDocument(
            passages = listOf(
                passage(0, "Dédicace"),
                passage(1, "PREMIÈRE PARTIE COMBRAY", blockType = "heading", headingLevel = 1),
                passage(2, "Longtemps, je me suis couché de bonne heure."),
            ),
            focusOrdinal = 0,
            bodyFontSizeSp = 20f,
        )
        val start = document.text.text.indexOf("Longtemps")
        val position = readerPositionForPage(
            document = document,
            page = MeasuredPage(
                text = document.text.subSequence(start, document.text.length),
                startOffset = start,
                endOffset = document.text.length,
            ),
            windowCharacterOffset = 0,
            volumeCharacterCount = document.text.length,
        )

        assertEquals(2, position.anchor.ordinal)
        // La page commence au premier mot du passage : l'ancrage y est exactement.
        assertEquals(0, position.anchor.characterOffset)
        // La page va jusqu'au bout de la fenêtre : la borne de fin est la fin du dernier passage.
        assertEquals(2, position.endAnchor.ordinal)
        assertEquals("Longtemps, je me suis couché de bonne heure.".length, position.endAnchor.characterOffset)
        assertTrue(position.progress > 0f)
    }

    @Test
    fun progressLabelDoesNotClaimZeroAfterReadingHasStarted() {
        assertEquals("Début du volume", volumeProgressLabel(0f))
        assertEquals("0,4 % du volume", volumeProgressLabel(0.004f))
    }

    @Test
    fun majorSectionLabelKeepsTheUsefulTitle() {
        assertEquals("COMBRAY", compactSectionLabel("PREMIÈRE PARTIE COMBRAY"))
        assertEquals("UN AMOUR DE SWANN", compactSectionLabel("DEUXIÈME PARTIE — UN AMOUR DE SWANN"))
        assertEquals("NOMS DE PAYS : LE NOM", tocEntryLabel("TROISIÈME PARTIE NOMS DE PAYS : LE NOM"))
    }

    @Test
    fun canonicalSectionTitleSeparatesHierarchyFromItsName() {
        assertEquals(
            TocDisplayTitle("Première partie", "Autour de Mme Swann"),
            splitTocTitle("Première partie — Autour de Mme Swann"),
        )
        assertEquals(TocDisplayTitle(null, "II"), splitTocTitle("II"))
    }

    @Test
    fun everyEditorialDivisionPlacesItsTitleOnTheFollowingLine() {
        assertEquals(
            "PREMIÈRE PARTIE\nCOMBRAY",
            formatReaderHeading("PREMIÈRE PARTIE COMBRAY"),
        )
        assertEquals(
            "Deuxième partie\nUn amour de Swann",
            formatReaderHeading("Deuxième partie — Un amour de Swann"),
        )
        assertEquals(
            "CHAPITRE PREMIER\nTansonville",
            formatReaderHeading("CHAPITRE PREMIER Tansonville"),
        )
        assertEquals(
            "CHAPITRE II\nSéjour à Venise",
            formatReaderHeading("CHAPITRE II — Séjour à Venise"),
        )
        assertEquals("DEUXIÈME PARTIE", formatReaderHeading("DEUXIÈME PARTIE[1]"))
        // Intitulés tels que publiés par le corpus de lireproust.fr.
        assertEquals(
            "PREMIÈRE PARTIE\nCOMBRAY · I",
            formatReaderHeading("PREMIÈRE PARTIE COMBRAY · I"),
        )
        assertEquals(
            "DEUXIÈME PARTIE\nCHAPITRE PREMIER",
            formatReaderHeading("DEUXIÈME PARTIE [ 1 ] · CHAPITRE PREMIER"),
        )
    }

    @Test
    fun tableOfContentsRangeExplainsTheExtentInsteadOfOnlyTheStart() {
        assertEquals("début–35 %", tocRangeLabel(0, 35_000, 100_000))
        assertEquals("35 %–fin", tocRangeLabel(35_000, 100_000, 100_000))
    }

    private fun passage(
        ordinal: Int,
        text: String,
        blockType: String = "paragraph",
        headingLevel: Int? = null,
    ) = Passage(
        rowId = ordinal.toLong(),
        stableId = "passage-$ordinal",
        volumeId = "swann",
        ordinal = ordinal,
        blockType = blockType,
        headingLevel = headingLevel,
        text = text,
    )

    @Test
    fun noticeLinesAreRejoinedButItemsAndParagraphsKept() {
        val notice = "TITRE — NOTICE\n\nTexte littéraire : Proust.\nTranscriptions : Wikisource ; le statut\nest consigné ailleurs.\n\nAjout éditorial signalé : passage\ntranscrit du manuscrit."
        assertEquals(
            "TITRE — NOTICE\n\nTexte littéraire : Proust.\nTranscriptions : Wikisource ; le statut est consigné ailleurs.\n\nAjout éditorial signalé : passage transcrit du manuscrit.",
            unwrapNotice(notice),
        )
    }

    @Test
    fun forcedBreakStartsAPageExactlyAtTheRestoredAnchor() {
        // La coupure tombe dans la page : elle la raccourcit.
        assertEquals(120, clampPageEnd(offset = 0, pageEnd = 400, forcedBreak = 120))
        // Absente, au début ou au-delà de la page : rien ne change.
        assertEquals(400, clampPageEnd(offset = 0, pageEnd = 400, forcedBreak = null))
        assertEquals(400, clampPageEnd(offset = 120, pageEnd = 400, forcedBreak = 120))
        assertEquals(400, clampPageEnd(offset = 0, pageEnd = 400, forcedBreak = 400))
        assertEquals(400, clampPageEnd(offset = 0, pageEnd = 400, forcedBreak = 900))
    }

    @Test
    fun theTruncatedLastPageOfAWindowIsNotShownBeforeTheVolumeEnds() {
        fun page(start: Int, end: Int) = MeasuredPage(AnnotatedString("x".repeat(end - start)), start, end)
        val pages = listOf(page(0, 100), page(100, 200), page(200, 230))
        assertEquals(pages.take(2), truncatedWindowPagesRemoved(pages, windowReachesVolumeEnd = false, focusOffset = 0))
        // À la fin du volume, la dernière page est la vraie dernière page.
        assertEquals(pages, truncatedWindowPagesRemoved(pages, windowReachesVolumeEnd = true, focusOffset = 0))
        // Si l'ancrage demandé est sur la dernière page, elle reste visible.
        assertEquals(pages, truncatedWindowPagesRemoved(pages, windowReachesVolumeEnd = false, focusOffset = 210))
        // Une fenêtre d'une seule page n'est jamais vidée.
        assertEquals(pages.take(1), truncatedWindowPagesRemoved(pages.take(1), windowReachesVolumeEnd = false, focusOffset = 0))
    }

    @Test
    fun searchHighlightColoursExactlyTheOccurrenceInTheDocument() {
        val passages = listOf(
            passage(1, "Longtemps, je me suis couché de bonne heure."),
            passage(2, "Parfois, à peine ma bougie éteinte."),
        )
        val color = androidx.compose.ui.graphics.Color(0xFFEADBED)
        val document = buildReaderDocument(
            passages = passages,
            focusOrdinal = 1,
            bodyFontSizeSp = 20f,
            highlight = fr.samp.proustreader.data.TextHighlight("swann", 2, 20, 6),
            highlightColor = color,
        )
        val marked = document.text.spanStyles.single { it.item.background == color }
        assertEquals("bougie", document.text.text.substring(marked.start, marked.end))
    }
}

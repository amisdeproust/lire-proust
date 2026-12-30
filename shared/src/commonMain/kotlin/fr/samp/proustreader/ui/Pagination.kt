package fr.samp.proustreader.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import fr.samp.proustreader.data.Passage

data class MeasuredPage(
    val text: AnnotatedString,
    val startOffset: Int,
    val endOffset: Int,
    val lineCount: Int = 1,
)

data class ReaderDocument(
    val text: AnnotatedString,
    val focusOffset: Int,
    val passageRanges: List<PassageRange>,
    /** L'ancrage est la fin du passage visé ([PASSAGE_END_OFFSET]) : on montre la page qui la précède. */
    val focusAtPassageEnd: Boolean = false,
)

/**
 * Décalage qui désigne la fin d'un passage : la lecture reprend à la page qui finit avec lui
 * (page précédente demandée depuis la première page d'une fenêtre). Ramené autrefois au dernier
 * caractère, il coupait la page avant ce caractère : la dédicace « À Monsieur Gaston Calmette »
 * réduite à « e », ou un point final seul en haut de page.
 */
const val PASSAGE_END_OFFSET: Int = Int.MAX_VALUE

data class ReaderPosition(
    val anchor: fr.samp.proustreader.data.TextAnchor,
    val progress: Float,
    /** Premier caractère qui suit la page (borne exclue) : sert à savoir si un signet tombe dans la page. */
    val endAnchor: fr.samp.proustreader.data.TextAnchor = anchor,
)

data class PassageRange(
    val ordinal: Int,
    val startOffset: Int,
    val endOffset: Int,
    val characterOffsetInWindow: Int,
    /** Tirets conditionnels insérés à l'affichage (iOS) ; null si le texte affiché est celui du corpus. */
    val hyphenation: fr.samp.proustreader.data.SoftHyphenatedText? = null,
) {
    /** Longueur du passage dans le texte du corpus. */
    val logicalLength: Int get() = hyphenation?.original?.length ?: (endOffset - startOffset)

    /** Décalage dans le passage (texte du corpus) d'une position du document affiché. */
    fun logicalOffset(documentOffset: Int): Int {
        val inPassage = (documentOffset - startOffset).coerceIn(0, endOffset - startOffset)
        return hyphenation?.logicalOffset(inPassage) ?: inPassage
    }
}

fun buildReaderDocument(
    passages: List<Passage>,
    focusOrdinal: Int,
    bodyFontSizeSp: Float,
    focusCharacterOffset: Int = 0,
    highlight: fr.samp.proustreader.data.TextHighlight? = null,
    highlightColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    softHyphenation: Boolean = false,
): ReaderDocument {
    val text = AnnotatedString.Builder()
    val passageRanges = mutableListOf<PassageRange>()
    var characterOffsetInWindow = 0
    var focusOffset = 0
    var focusAtPassageEnd = false
    passages.forEachIndexed { index, passage ->
        if (index > 0) text.append("\n\n")
        val isDedication = passage.isDedication()
        val isHeading = passage.isDisplayHeading()
        val hyphenation = if (softHyphenation && !isDedication && !isHeading) {
            fr.samp.proustreader.data.FrenchHyphenator.hyphenate(passage.text).takeIf { it.insertions.isNotEmpty() }
        } else {
            null
        }
        val displayText = when {
            isDedication -> formatDedication(passage.text)
            isHeading -> formatReaderHeading(passage.text)
            else -> hyphenation?.display ?: passage.text
        }
        fun displayOffset(logical: Int): Int = hyphenation?.displayOffset(logical) ?: logical
        if (passage.ordinal == focusOrdinal) {
            val logicalLength = hyphenation?.original?.length ?: displayText.length
            if (focusCharacterOffset == PASSAGE_END_OFFSET) {
                focusAtPassageEnd = true
                focusOffset = text.length + displayText.length
            } else {
                focusOffset = text.length + displayOffset(
                    focusCharacterOffset.coerceIn(0, (logicalLength - 1).coerceAtLeast(0)),
                )
            }
        }
        val passageStart = text.length
        text.append(displayText)
        passageRanges += PassageRange(
            ordinal = passage.ordinal,
            startOffset = passageStart,
            endOffset = text.length,
            characterOffsetInWindow = characterOffsetInWindow,
            hyphenation = hyphenation,
        )
        characterOffsetInWindow += passage.text.length
        // Occurrence de recherche : fond coloré, seulement sur le texte courant (non reformaté).
        if (
            highlight != null && highlight.ordinal == passage.ordinal && highlight.length > 0 &&
            !isDedication && !isHeading && highlight.start < passage.text.length
        ) {
            text.addStyle(
                SpanStyle(background = highlightColor),
                passageStart + displayOffset(highlight.start),
                passageStart + displayOffset((highlight.start + highlight.length).coerceAtMost(passage.text.length)),
            )
        }
        if (isDedication) {
            text.addStyle(
                ParagraphStyle(
                    textAlign = TextAlign.End,
                    lineHeight = (bodyFontSizeSp * 1.25f).sp,
                    textIndent = TextIndent.None,
                ),
                passageStart,
                text.length,
            )
            text.addStyle(
                SpanStyle(
                    fontSize = (bodyFontSizeSp * 0.82f).sp,
                    fontStyle = FontStyle.Italic,
                ),
                passageStart,
                text.length,
            )
        } else if (isHeading) {
            text.addStyle(
                ParagraphStyle(
                    textAlign = TextAlign.Center,
                    lineHeight = ((bodyFontSizeSp + 3f) * 1.3f).sp,
                    textIndent = TextIndent.None,
                ),
                passageStart,
                text.length,
            )
            text.addStyle(
                SpanStyle(
                    fontSize = (bodyFontSizeSp + 3f).sp,
                    fontWeight = FontWeight.Medium,
                ),
                passageStart,
                text.length,
            )
        }
    }
    return ReaderDocument(text.toAnnotatedString(), focusOffset, passageRanges, focusAtPassageEnd)
}

fun Passage.isDisplayHeading(): Boolean {
    if (blockType == "heading") return true
    val letters = text.filter(Char::isLetter)
    return ordinal <= 3 && text.length <= 120 && letters.isNotEmpty() && letters.all(Char::isUpperCase)
}

fun Passage.isDedication(): Boolean {
    if (blockType == "dedication") return true
    if (ordinal > 5 || text.length > 120) return false
    val normalized = text.trim().uppercase()
    return normalized.startsWith("À MONSIEUR ") ||
        normalized.startsWith("A MONSIEUR ") ||
        normalized.startsWith("À MADAME ") ||
        normalized.startsWith("A MADAME ")
}

/**
 * Premier passage à charger pour montrer la page qui finit avec le passage [focusOrdinal] : si
 * c'est un titre ou une dédicace, on remonte jusqu'au premier de ceux qui se suivent, pour qu'ils
 * forment une seule page et non une page chacun. [preceding] : passages qui finissent par lui.
 */
fun titleRunStart(preceding: List<Passage>, focusOrdinal: Int): Int =
    preceding.sortedByDescending { it.ordinal }
        .dropWhile { it.ordinal > focusOrdinal }
        .takeWhile { it.isDedication() || it.isDisplayHeading() }
        .lastOrNull()?.ordinal ?: focusOrdinal

/** Nombre de passages relus avant l'ancrage pour [titleRunStart] : trois blocs de dédicace et deux titres. */
const val TITLE_RUN_LOOKBACK: Int = 6

fun formatDedication(text: String): String {
    val dedication = Regex(
        pattern = "^[ÀA]\\s+(MONSIEUR|MADAME)\\s+(.+)$",
        option = RegexOption.IGNORE_CASE,
    ).matchEntire(text.trim()) ?: return text.trim()
    val honorific = dedication.groupValues[1].lowercase().replaceFirstChar { it.titlecase() }
    val recipient = dedication.groupValues[2]
        .lowercase()
        .split(Regex("\\s+"))
        .joinToString(" ") { word ->
            if (word in setOf("de", "du", "des", "la", "le")) word
            else word.replaceFirstChar { it.titlecase() }
        }
    return "À $honorific $recipient"
}

fun formatReaderHeading(text: String): String {
    // Les titres du corpus conservent parfois un appel de note de Wikisource (« [1] », « [ 1 ] »).
    val cleaned = text.replace(Regex("\\s*\\[\\s*\\d+\\s*]"), "").replace(Regex("\\s+"), " ").trim()
    val divisionAndTitle = Regex(
        pattern = "^((?:(?:PREMIÈRE|DEUXIÈME|TROISIÈME|QUATRIÈME|CINQUIÈME|SIXIÈME|SEPTIÈME)\\s+PARTIE|CHAPITRE\\s+(?:PREMIER|PREMIÈRE|[IVXLCDM]+)))\\s+(?:[-—:·]\\s*)?(.+)$",
        option = RegexOption.IGNORE_CASE,
    ).matchEntire(cleaned) ?: return cleaned
    return "${divisionAndTitle.groupValues[1]}\n${divisionAndTitle.groupValues[2]}"
}

fun volumeProgressForOffset(
    document: ReaderDocument,
    offset: Int,
    windowCharacterOffset: Int,
    volumeCharacterCount: Int,
): Float {
    if (document.passageRanges.isEmpty() || volumeCharacterCount <= 0) return 0f
    val passage = document.passageRanges.lastOrNull { it.startOffset <= offset }
        ?: document.passageRanges.first()
    val charactersWithinPassage = passage.logicalOffset(offset)
    val absoluteCharacterOffset = windowCharacterOffset +
        passage.characterOffsetInWindow +
        charactersWithinPassage
    return (absoluteCharacterOffset.toFloat() / volumeCharacterCount)
        .coerceIn(0f, 1f)
}

fun readerPositionForPage(
    document: ReaderDocument,
    page: MeasuredPage,
    windowCharacterOffset: Int,
    volumeCharacterCount: Int,
): ReaderPosition {
    // L'ancrage est le premier caractère de la page : c'est là que la pagination coupe
    // à la reprise (clampPageEnd), si bien que la page rouverte est la page quittée, et
    // qu'après un changement de typographie la lecture reprend à la même première phrase.
    // La progression reste calculée au milieu de la page.
    val pageMiddleOffset = (page.startOffset + page.endOffset) / 2
    // Passage qui contient le début de la page, ou, si la page commence dans l'intervalle
    // qui sépare deux passages, le passage suivant (ancrage à son premier caractère).
    val passage = document.passageRanges.firstOrNull { page.startOffset < it.endOffset }
        ?: document.passageRanges.last()
    val characterOffset = passage.logicalOffset(page.startOffset)
    val endPassage = document.passageRanges.firstOrNull { page.endOffset < it.endOffset }
    val endAnchor = if (endPassage == null) {
        val last = document.passageRanges.last()
        fr.samp.proustreader.data.TextAnchor("", last.ordinal, last.logicalLength)
    } else {
        fr.samp.proustreader.data.TextAnchor(
            volumeId = "",
            ordinal = endPassage.ordinal,
            characterOffset = endPassage.logicalOffset(page.endOffset),
        )
    }
    return ReaderPosition(
        endAnchor = endAnchor,
        anchor = fr.samp.proustreader.data.TextAnchor(
            volumeId = "",
            ordinal = passage.ordinal,
            characterOffset = characterOffset,
        ),
        progress = volumeProgressForOffset(
            document = document,
            offset = pageMiddleOffset,
            windowCharacterOffset = windowCharacterOffset,
            volumeCharacterCount = volumeCharacterCount,
        ),
    )
}

fun paginateMeasuredText(
    text: String,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    maxWidthPx: Int,
    maxHeightPx: Int,
): List<String> {
    return paginateMeasuredPages(AnnotatedString(text), textMeasurer, style, maxWidthPx, maxHeightPx)
        .map { it.text.text }
}

fun paginateMeasuredPages(
    text: AnnotatedString,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    maxWidthPx: Int,
    maxHeightPx: Int,
    forcedBreak: Int? = null,
): List<MeasuredPage> = paginateDocument(text, textMeasurer, style, maxWidthPx, maxHeightPx, forcedBreak).pages

/**
 * Pages et texte à afficher. [text] a la même longueur que le texte d'entrée : seuls les tirets
 * conditionnels qui finissent une ligne y sont devenus des traits d'union visibles.
 */
class PaginatedDocument(val text: AnnotatedString, val pages: List<MeasuredPage>)

/**
 * Comme [paginateMeasuredPages] ; avec [visibleHyphens], chaque tiret conditionnel (U+00AD) qui
 * termine une ligne est remplacé par un trait d'union visible, car le moteur de texte iOS coupe
 * à ces tirets sans les dessiner. Le remplacement garde la longueur : les décalages ne bougent pas.
 */
fun paginateDocument(
    text: AnnotatedString,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    maxWidthPx: Int,
    maxHeightPx: Int,
    forcedBreak: Int? = null,
    visibleHyphens: Boolean = false,
): PaginatedDocument {
    if (text.isBlank() || maxWidthPx <= 0 || maxHeightPx <= 0) return PaginatedDocument(text, emptyList())
    val original = text
    val indented = style.hasFirstLineIndent()
    @Suppress("NAME_SHADOWING")
    var text = text
    val pages = mutableListOf<MeasuredPage>()
    var offset = 0
    val constraints = Constraints(maxWidth = maxWidthPx, maxHeight = maxHeightPx)

    while (offset < text.length) {
        val remaining = text.length - offset
        fun fits(length: Int): Boolean {
            val candidate = pageText(text, offset, offset + length, indented)
            return !textMeasurer.measure(
                text = candidate,
                style = style,
                constraints = constraints,
            ).didOverflowHeight
        }

        var low = 1
        var high = minOf(INITIAL_PAGE_PROBE, remaining)
        var best = 1

        while (high < remaining && fits(high)) {
            best = high
            low = high + 1
            high = minOf(high * 2, remaining)
        }

        if (high == remaining && fits(high)) {
            best = high
            low = high + 1
        } else {
            high -= 1
        }

        while (low <= high) {
            val middle = (low + high) ushr 1
            if (fits(middle)) {
                best = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }

        val rawEnd = (offset + best).coerceAtMost(text.length)
        var trimmedEnd = rawEnd
        while (trimmedEnd > offset && text[trimmedEnd - 1].isWhitespace()) trimmedEnd--
        val candidate = pageText(text, offset, trimmedEnd.coerceAtLeast(offset + 1), indented)
        val candidateLayout = textMeasurer.measure(
            text = candidate,
            style = style,
            constraints = constraints,
        )
        val lineCount = candidateLayout.lineCount.coerceAtLeast(1)
        fun measurePage() = textMeasurer.measure(
            text = pageText(text, offset, text.length, indented),
            style = style,
            overflow = TextOverflow.Clip,
            maxLines = lineCount,
            constraints = constraints,
        )
        var continuedLayout = measurePage()
        if (visibleHyphens) {
            val atLineEnds = softHyphensAtLineEnds(continuedLayout, original, offset)
            if (atLineEnds.isNotEmpty()) {
                text = text.withCharacterAt(atLineEnds, VISIBLE_HYPHEN)
                continuedLayout = measurePage()
                // Un trait d'union que la nouvelle mise en page ne laisse pas en fin de ligne
                // redevient un tiret conditionnel.
                val kept = softHyphensAtLineEnds(continuedLayout, original, offset).toSet()
                val misplaced = atLineEnds.filter { it !in kept }
                if (misplaced.isNotEmpty()) {
                    text = text.withCharacterAt(misplaced, fr.samp.proustreader.data.SOFT_HYPHEN)
                    continuedLayout = measurePage()
                }
            }
        }
        val continuedEnd = offset + continuedLayout.getLineEnd(
            lineIndex = (continuedLayout.lineCount - 1).coerceAtLeast(0),
            visibleEnd = true,
        )
        val pageEnd = clampPageEnd(offset, continuedEnd.coerceIn(offset + 1, text.length), forcedBreak)
        if (pageEnd > offset) {
            pages += MeasuredPage(
                text = text.subSequence(offset, pageEnd),
                startOffset = offset,
                endOffset = pageEnd,
                lineCount = lineCount,
            )
        }
        offset = pageEnd
        // Une page ne commence jamais par un blanc, même coupée à [forcedBreak] (fin de passage).
        while (offset < text.length && text[offset].isWhitespace()) offset++
    }
    return PaginatedDocument(text, pages)
}

/**
 * Texte d'une page, de [start] à [end]. Une page qui commence au milieu d'un paragraphe n'a pas
 * de retrait de première ligne : sans cela, chaque page commençait en retrait, comme un nouveau
 * paragraphe (retour de test du 21/12/2026). La mesure et l'affichage passent tous deux par ici.
 *
 * La fin d'un style de paragraphe vaut un passage à la ligne : posée devant un « \n », elle ajoute
 * une ligne vide. Le style n'est donc posé que si le texte a un retrait ([indented]), et il couvre
 * tout le passage, vers compris, au lieu de s'arrêter au premier vers.
 */
fun pageText(text: AnnotatedString, start: Int, end: Int, indented: Boolean): AnnotatedString {
    val slice = text.subSequence(start, end)
    val midParagraph = start > 0 && text[start - 1] != '\n'
    if (!indented || !midParagraph || slice.isEmpty()) return slice
    val firstBreak = slice.text.indexOf("\n\n").let { if (it < 0) slice.length else it }
    if (slice.paragraphStyles.any { it.start < firstBreak && it.end > 0 }) return slice
    return AnnotatedString.Builder(slice).apply {
        addStyle(ParagraphStyle(textIndent = TextIndent.None), 0, firstBreak)
    }.toAnnotatedString()
}

/** Vrai si le style met les premières lignes en retrait. */
fun TextStyle.hasFirstLineIndent(): Boolean = (textIndent?.firstLine?.value ?: 0f) != 0f

/** Trait d'union dessiné à la place d'un tiret conditionnel en fin de ligne. */
const val VISIBLE_HYPHEN: Char = '-'

/**
 * Positions (décalées de [base]) des lignes de [layout] qui finissent juste après une position
 * où [reference] porte un tiret conditionnel, que ce tiret ait déjà été rendu visible ou non.
 */
fun softHyphensAtLineEnds(layout: TextLayoutResult, reference: CharSequence, base: Int = 0): List<Int> =
    (0 until layout.lineCount).mapNotNull { line ->
        val index = base + layout.getLineEnd(line, visibleEnd = false) - 1
        index.takeIf { it >= base && it < reference.length && reference[it] == fr.samp.proustreader.data.SOFT_HYPHEN }
    }

/** Copie où les caractères aux [positions] sont remplacés par [char], styles conservés. */
fun AnnotatedString.withCharacterAt(positions: Collection<Int>, char: Char): AnnotatedString {
    if (positions.isEmpty()) return this
    val chars = text.toCharArray()
    positions.forEach { if (it in chars.indices) chars[it] = char }
    return AnnotatedString(chars.concatToString(), spanStyles = spanStyles, paragraphStyles = paragraphStyles)
}

/**
 * Coupe la page à [forcedBreak] lorsqu'il tombe à l'intérieur : une page commence ainsi
 * exactement à la position de lecture restaurée (ancrage), quelle que soit la fenêtre de
 * passages chargée autour d'elle. Sans cette coupure, le découpage dépendait du début de
 * la fenêtre et la page rouverte après un redémarrage pouvait différer de la page quittée.
 */
fun clampPageEnd(offset: Int, pageEnd: Int, forcedBreak: Int?): Int =
    if (forcedBreak != null && forcedBreak > offset && forcedBreak < pageEnd) forcedBreak else pageEnd

fun findPageIndexForOffset(pages: List<MeasuredPage>, offset: Int): Int {
    if (pages.isEmpty()) return 0
    val containingPage = pages.indexOfFirst { offset >= it.startOffset && offset < it.endOffset }
    if (containingPage >= 0) return containingPage
    val followingPage = pages.indexOfFirst { offset < it.startOffset }
    return if (followingPage >= 0) followingPage else pages.lastIndex
}

fun findNaturalBreak(text: String, start: Int, proposedEnd: Int): Int {
    if (proposedEnd >= text.length) return text.length
    val minimum = start + ((proposedEnd - start) * 0.72f).toInt()
    for (index in proposedEnd downTo minimum) {
        if (text[index - 1].isWhitespace()) return index
    }
    return proposedEnd
}

private const val INITIAL_PAGE_PROBE = 2_048

/**
 * Pages montrables d'une fenêtre : sauf à la fin du volume, la dernière page est retirée, car elle
 * est coupée par la fin du texte chargé et non par la hauteur de l'écran. Elle est conservée si
 * elle contient l'ancrage demandé (fenêtre trop courte), ou si elle est la seule page.
 */
fun truncatedWindowPagesRemoved(
    pages: List<MeasuredPage>,
    windowReachesVolumeEnd: Boolean,
    focusOffset: Int,
): List<MeasuredPage> {
    if (windowReachesVolumeEnd || pages.size <= 1) return pages
    val last = pages.last()
    if (focusOffset >= last.startOffset) return pages
    return pages.dropLast(1)
}

package fr.samp.proustreader.data

/**
 * Signet local. Les champs reprennent ceux du `payload` d'un signet de lireproust.fr
 * (`section`, `volume`, `paragraph`, `displayNumber`, `heading`, `volumeTitle`, `incipit`,
 * `savedAt`, `updatedAt`), pour qu'une synchronisation future reste possible sans conversion ;
 * l'ancrage exact (`anchor`) est propre à l'application, qui marque une page et non une section.
 * Voir docs/decisions/0006-signets-locaux.md.
 */
data class Bookmark(
    val clientId: String,
    val anchor: TextAnchor,
    val volumePosition: Int,
    val volumeTitle: String,
    val sectionId: String?,
    val sectionNumber: String?,
    val paragraphId: String?,
    val heading: String?,
    val incipit: String,
    val savedAt: String,
    val updatedAt: String,
)

/** Description d'un ancrage, lue dans le corpus pour créer un signet. */
data class AnchorContext(
    val volumePosition: Int,
    val volumeTitle: String,
    val sectionId: String?,
    val sectionNumber: String?,
    val paragraphId: String?,
    val incipit: String,
)

/** Ordre de lecture de deux ancrages du même volume. */
fun TextAnchor.compareInVolume(other: TextAnchor): Int =
    compareValuesBy(this, other, { it.ordinal }, { it.characterOffset })

/** Vrai si l'ancrage est dans l'intervalle [start, endExclusive) du même volume. */
fun TextAnchor.isInRange(start: TextAnchor, endExclusive: TextAnchor?): Boolean =
    volumeId == start.volumeId &&
        compareInVolume(start) >= 0 &&
        (endExclusive == null || compareInVolume(endExclusive) < 0)

/**
 * Identifiant client d'un signet, conforme à la contrainte de l'API du site
 * (`^[A-Za-z0-9._:-]+$`, 64 caractères au plus).
 */
fun bookmarkClientId(anchor: TextAnchor): String =
    "b:${anchor.volumeId}:${anchor.ordinal}:${anchor.characterOffset}"
        .map { if (it.isLetterOrDigit() && it.code < 128 || it in "._:-") it else '-' }
        .joinToString("")
        .take(64)

/**
 * Premiers mots du texte à partir de l'ancrage : blancs ordinaires réduits à une espace,
 * espaces insécables conservées, coupure à un mot, jamais au milieu d'une paire surrogate.
 */
fun bookmarkIncipit(text: String, characterOffset: Int, maxLength: Int = BOOKMARK_INCIPIT_LENGTH): String {
    val tail = text.substring(characterOffset.coerceIn(0, text.length))
        .replace(Regex("[ \\t\\r\\n]+"), " ")
        .trim(' ')
    if (tail.length <= maxLength) return tail
    var cut = tail.substring(0, maxLength)
    if (cut.last().isHighSurrogate()) cut = cut.dropLast(1)
    val space = cut.lastIndexOf(' ')
    if (space > maxLength / 2) cut = cut.substring(0, space)
    return cut.trimEnd(' ', ',', ';', ':', ' ', ' ') + "…"
}

const val BOOKMARK_INCIPIT_LENGTH = 90

/** Ordre d'affichage : volume, puis position dans le volume. */
fun List<Bookmark>.inReadingOrder(): List<Bookmark> = sortedWith(
    compareBy<Bookmark> { it.volumePosition }
        .thenBy { it.anchor.ordinal }
        .thenBy { it.anchor.characterOffset },
)


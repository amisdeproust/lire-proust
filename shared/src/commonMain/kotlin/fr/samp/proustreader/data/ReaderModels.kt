package fr.samp.proustreader.data

data class Volume(
    val id: String,
    val position: Int,
    val title: String,
    val blockCount: Int,
    val characterCount: Int,
)

/** Provenance d'un tome, telle que consignée par le corpus de lireproust.fr. */
data class CorpusSource(
    val volumeTitle: String,
    val sourceUrl: String,
    val revisionId: Long,
    val revisionTimestamp: String,
    val license: String,
    val licenseUrl: String,
    val contributorsCount: Int,
) {
    val revisionUrl: String
        get() = "https://fr.wikisource.org/w/index.php?oldid=$revisionId"
}

/** Informations générales sur le corpus embarqué. */
data class CorpusInfo(
    val version: String,
    val notice: String,
    val sources: List<CorpusSource>,
)

data class Passage(
    val rowId: Long,
    val stableId: String,
    val volumeId: String,
    val ordinal: Int,
    val blockType: String,
    val headingLevel: Int?,
    val text: String,
)

data class SearchResult(
    val passage: Passage,
    val volumeTitle: String,
    val matchCharacterOffset: Int = 0,
    /** Longueur de l'occurrence à surligner dans le lecteur (0 : rien à surligner). */
    val matchLength: Int = 0,
)

/** Occurrence de recherche à surligner : passage et étendue dans son texte. */
data class TextHighlight(
    val volumeId: String,
    val ordinal: Int,
    val start: Int,
    val length: Int,
)

data class TableOfContentsEntry(
    val volumeId: String,
    val ordinal: Int,
    val title: String,
    val level: Int,
    val characterOffset: Int = 0,
    val volumeCharacterOffset: Int = 0,
    /** Identifiant de section de lireproust.fr (`t1-s001`) pour une entrée de section, sinon null. */
    val sectionId: String? = null,
)

data class TextAnchor(
    val volumeId: String,
    val ordinal: Int,
    val characterOffset: Int = 0,
)

enum class ReadingMode {
    Continuous,
    Paginated,
}

/**
 * Ambiance de lecture, comme sur lireproust.fr : Ivoire (défaut), Sépia, Nuit, ou Système, qui
 * suit le mode sombre d'Android (Nuit si sombre, Ivoire sinon).
 */
enum class ReaderAmbiance {
    Ivory,
    Sepia,
    Night,
    System,
    ;

    fun isDark(systemInDarkTheme: Boolean): Boolean =
        this == Night || (this == System && systemInDarkTheme)

    /** Ambiance réellement appliquée : Système est résolu en Nuit ou en Ivoire. */
    fun resolved(systemInDarkTheme: Boolean): ReaderAmbiance = when (this) {
        System -> if (systemInDarkTheme) Night else Ivory
        else -> this
    }
}

data class TypographySettings(
    val fontSizeSp: Float = 20f,
    val lineHeightMultiplier: Float = 1.52f,
    val horizontalMarginDp: Float = 24f,
    val paragraphSpacingDp: Float = 18f,
    val firstLineIndentEm: Float = 0f,
    val justified: Boolean = true,
    val hyphenation: Boolean = true,
)

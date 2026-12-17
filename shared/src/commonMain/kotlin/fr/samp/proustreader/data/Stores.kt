package fr.samp.proustreader.data

import kotlin.random.Random

/**
 * Accès au corpus embarqué, en lecture seule. Implémenté par chaque système sur la base SQLite
 * distribuée avec l'application (Android : `CorpusRepository`). Appels bloquants : l'interface
 * les fait sur `Dispatchers.IO`.
 */
interface CorpusAccess {
    fun loadVolumes(): List<Volume>
    fun loadCorpusInfo(): CorpusInfo
    fun loadWindow(volumeId: String, centerOrdinal: Int = 0, radius: Int = 2): List<Passage>
    fun loadPassages(volumeId: String): List<Passage>
    fun loadNavigation(volumeId: String): List<TableOfContentsEntry>
    fun neighbourSection(volumeId: String, ordinal: Int, direction: Int): TableOfContentsEntry?
    fun randomSection(random: Random = Random.Default): TableOfContentsEntry?
    fun anchorContext(anchor: TextAnchor): AnchorContext?
    fun countCharactersBefore(volumeId: String, ordinal: Int): Int
    fun search(
        rawQuery: String,
        limit: Int = 100,
        volumeId: String? = null,
        exactPhrase: Boolean = false,
    ): List<SearchResult>
}

/** Réglages et dernière position de lecture, conservés sur l'appareil. */
interface ReaderSettingsStore {
    fun read(): ReaderPreferencesSnapshot
    fun saveAmbiance(ambiance: ReaderAmbiance)
    fun savePosition(volumeId: String, ordinal: Int, characterOffset: Int, readingMode: ReadingMode)
    fun saveTypography(settings: TypographySettings)
}

/** Signets locaux (ADR 0006). */
interface BookmarkRepository {
    fun list(): List<Bookmark>

    /** Ajoute (ou remplace) le signet ; renvoie la liste à jour. */
    fun add(anchor: TextAnchor, context: AnchorContext, heading: String?): List<Bookmark>

    /** Retire les signets indiqués ; renvoie la liste à jour. */
    fun remove(clientIds: Collection<String>): List<Bookmark>
}

/** Actualités de la SAMP (ADR 0008). */
interface NewsSource {
    fun current(): NewsSnapshot

    /** Interroge le site si le délai est écoulé ; renvoie le nouvel état, ou `null` s'il n'était pas dû. */
    fun refreshIfDue(): NewsSnapshot?

    fun markSeen(ids: Collection<String>): NewsSnapshot
}

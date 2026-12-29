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
    /** Passages à partir de [firstOrdinal] : au moins [minPassages], et de quoi remplir plusieurs pages. */
    fun loadWindow(volumeId: String, firstOrdinal: Int = 0, minPassages: Int = 4): List<Passage>

    /**
     * Ordinal actuel du passage qui portait [oldOrdinal] dans un corpus de composition [fromLayout]
     * (voir [CORPUS_LAYOUT]) ; null si le corpus d'alors n'avait pas ce passage.
     */
    fun ordinalFromLayout(volumeId: String, oldOrdinal: Int, fromLayout: Int): Int?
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

/**
 * Composition du corpus embarqué. Elle augmente chaque fois que des passages sont ajoutés, ce qui
 * décale les ordinaux des suivants : la dernière position et les signets enregistrés avec une
 * composition plus ancienne sont alors convertis, une seule fois, avant l'ouverture du lecteur.
 * 1 : passages perdus à l'import depuis Wikisource, rétablis (retour de test du 29/12/2026).
 */
const val CORPUS_LAYOUT: Int = 1

/** Convertit un ordinal enregistré avec la composition donnée ; voir [CorpusAccess.ordinalFromLayout]. */
typealias OrdinalConversion = (volumeId: String, oldOrdinal: Int, fromLayout: Int) -> Int?

/** Réglages et dernière position de lecture, conservés sur l'appareil. */
interface ReaderSettingsStore {
    /** Vrai si la position enregistrée date d'une composition plus ancienne du corpus. */
    fun needsLayoutMigration(): Boolean
    fun migrateLayout(convert: OrdinalConversion)
    fun read(): ReaderPreferencesSnapshot
    fun saveAmbiance(ambiance: ReaderAmbiance)
    fun savePosition(volumeId: String, ordinal: Int, characterOffset: Int, readingMode: ReadingMode)
    fun saveTypography(settings: TypographySettings)
}

/** Signets locaux (ADR 0006). */
interface BookmarkRepository {
    /** Vrai si des signets datent d'une composition plus ancienne du corpus. */
    fun needsLayoutMigration(): Boolean
    fun migrateLayout(convert: OrdinalConversion)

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

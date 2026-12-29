package fr.samp.proustreader.data

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Accès en lecture seule à la base SQLite du corpus, commun à Android et iOS. Chaque système
 * fournit la connexion ([SqlDatabase]) : base copiée depuis les ressources sur Android, fichier
 * du paquet de l'application sur iOS. Les paramètres sont liés comme du texte, comme
 * `rawQuery` d'Android.
 */
open class SqlCorpusRepository(private val database: SqlDatabase) : CorpusAccess {
    override fun loadVolumes(): List<Volume> = database.query(
        """
        SELECT id, position, title, block_count, character_count
        FROM volume
        ORDER BY position
        """.trimIndent(),
        emptyList(),
    ) { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(
                    Volume(
                        id = cursor.getString(0),
                        position = cursor.getInt(1),
                        title = cursor.getString(2),
                        blockCount = cursor.getInt(3),
                        characterCount = cursor.getInt(4),
                    ),
                )
            }
        }
    }

    override fun loadCorpusInfo(): CorpusInfo {
        val version = database.query(
            "SELECT value FROM corpus_meta WHERE key = 'corpus_version'",
            emptyList(),
        ) { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else "" }
        val notice = database.query(
            "SELECT text FROM notice ORDER BY work_id LIMIT 1",
            emptyList(),
        ) { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else "" }
        val sources = database.query(
            """
            SELECT title, source_url, source_revision, revision_timestamp, license, license_url, contributors_count
            FROM volume
            ORDER BY position
            """.trimIndent(),
            emptyList(),
        ) { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        CorpusSource(
                            volumeTitle = cursor.getString(0),
                            sourceUrl = cursor.getString(1),
                            revisionId = cursor.getLong(2),
                            revisionTimestamp = cursor.getString(3),
                            license = cursor.getString(4),
                            licenseUrl = cursor.getString(5),
                            contributorsCount = cursor.getInt(6),
                        ),
                    )
                }
            }
        }
        return CorpusInfo(version = version, notice = notice, sources = sources)
    }

    /**
     * [minPassages] passages au moins, et assez de texte pour que la première page ne s'arrête pas là où
     * s'arrête la fenêtre : des vers ou des répliques de quelques mots ne remplissent pas un écran.
     */
    override fun loadWindow(volumeId: String, firstOrdinal: Int, minPassages: Int): List<Passage> {
        val candidates = database.query(
            """
            SELECT rowid, stable_id, volume_id, ordinal, block_type, heading_level, display_text
            FROM passage
            WHERE volume_id = ? AND ordinal >= ?
            ORDER BY ordinal
            LIMIT ?
            """.trimIndent(),
            listOf(volumeId, firstOrdinal.coerceAtLeast(0).toString(), WINDOW_MAX_PASSAGES.toString()),
            ::readPassages,
        )
        var characters = 0
        val count = candidates.indexOfFirst { passage ->
            characters += passage.text.length
            characters >= WINDOW_MIN_CHARACTERS
        }.let { if (it < 0) candidates.size else it + 1 }
        return candidates.take(count.coerceAtLeast(minPassages))
    }

    override fun ordinalFromLayout(volumeId: String, oldOrdinal: Int, fromLayout: Int): Int? = database.query(
        """
        SELECT ordinal
        FROM passage
        WHERE volume_id = ? AND added_layout <= CAST(? AS INTEGER)
        ORDER BY ordinal
        LIMIT 1 OFFSET ?
        """.trimIndent(),
        listOf(volumeId, fromLayout.toString(), oldOrdinal.coerceAtLeast(0).toString()),
    ) { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else null }

    /** Composition déclarée par la base, qui doit être [CORPUS_LAYOUT]. */
    fun corpusLayout(): Int? = database.query(
        "SELECT value FROM corpus_meta WHERE key = 'corpus_layout'",
        emptyList(),
    ) { cursor -> if (cursor.moveToFirst()) cursor.getString(0).toIntOrNull() else null }

    override fun loadPassages(volumeId: String): List<Passage> = database.query(
        """
        SELECT rowid, stable_id, volume_id, ordinal, block_type, heading_level, display_text
        FROM passage
        WHERE volume_id = ?
        ORDER BY ordinal
        """.trimIndent(),
        listOf(volumeId),
        ::readPassages,
    )

    fun loadTableOfContents(volumeId: String): List<TableOfContentsEntry> {
        val extractedHeadings = database.query(
            """
            SELECT p.volume_id, p.ordinal, p.display_text, COALESCE(p.heading_level, 1),
                   COALESCE((
                       SELECT SUM(LENGTH(previous.display_text))
                       FROM passage previous
                       WHERE previous.volume_id = p.volume_id AND previous.ordinal < p.ordinal
                   ), 0)
            FROM passage p
            WHERE p.volume_id = ? AND p.block_type = 'heading'
            ORDER BY p.ordinal
            """.trimIndent(),
            listOf(volumeId),
        ) { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        TableOfContentsEntry(
                            volumeId = cursor.getString(0),
                            ordinal = cursor.getInt(1),
                            title = cursor.getString(2),
                            level = cursor.getInt(3).coerceAtLeast(1),
                            volumeCharacterOffset = cursor.getInt(4),
                        ),
                    )
                }
            }
        }
        // Les titres du flux sont les divisions éditoriales vérifiées, insérées à la construction
        // du corpus devant le paragraphe exact où commence chaque partie ou chapitre
        // (tools/corpus/editorial_structure.json).
        return extractedHeadings
            .distinctBy { Triple(it.ordinal, it.characterOffset, it.title) }
            .sortedWith(compareBy<TableOfContentsEntry> { it.ordinal }.thenBy { it.level })
    }

    /**
     * Sommaire complet d'un volume : divisions éditoriales (parties, chapitres) et, sous elles,
     * les sections numérotées de lireproust.fr, dans l'ordre du texte.
     */
    override fun loadNavigation(volumeId: String): List<TableOfContentsEntry> =
        (loadTableOfContents(volumeId) + loadSections(volumeId))
            .sortedWith(compareBy<TableOfContentsEntry> { it.ordinal }.thenBy { it.level })

    /** Sections numérotées du volume, chacune ancrée sur son premier paragraphe. */
    fun loadSections(volumeId: String): List<TableOfContentsEntry> {
        val prefix = characterPrefix(volumeId)
        return database.query(
            """
            SELECT s.id, s.display_number, s.word_count, s.incipit,
                   (
                       SELECT MIN(p.ordinal)
                       FROM passage p
                       WHERE p.volume_id = s.volume_id AND p.section_id = s.id AND p.block_type = 'paragraph'
                   )
            FROM section s
            WHERE s.volume_id = ?
            ORDER BY s.number
            """.trimIndent(),
            listOf(volumeId),
        ) { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    if (cursor.isNull(4)) continue
                    val ordinal = cursor.getInt(4)
                    add(
                        TableOfContentsEntry(
                            volumeId = volumeId,
                            ordinal = ordinal,
                            title = sectionTitle(
                                displayNumber = cursor.getString(1),
                                wordCount = cursor.getInt(2),
                                incipit = cursor.getString(3),
                            ),
                            level = SECTION_LEVEL,
                            volumeCharacterOffset = prefix.getOrElse(ordinal) { 0 },
                            sectionId = cursor.getString(0),
                        ),
                    )
                }
            }
        }
    }

    /**
     * Section voisine de la position courante, en suivant la numérotation continue des 541 sections
     * de lireproust.fr : la section suivante de la dernière section d'un tome est la première du tome
     * suivant. `direction` vaut -1 (précédente) ou +1 (suivante) ; null aux deux extrémités.
     */
    override fun neighbourSection(volumeId: String, ordinal: Int, direction: Int): TableOfContentsEntry? {
        val current = database.query(
            """
            SELECT number
            FROM section
            WHERE volume_id = ? AND first_ordinal <= ?
            ORDER BY number DESC
            LIMIT 1
            """.trimIndent(),
            listOf(volumeId, ordinal.toString()),
        ) { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else null } ?: return null
        return sectionByNumber(current + direction.coerceIn(-1, 1))
    }

    /** Nombre total de sections numérotées de l'œuvre. */
    fun sectionCount(): Int = database.query("SELECT COUNT(*) FROM section", emptyList()) { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }

    /**
     * Section tirée uniformément parmi toutes les sections de l'œuvre, comme « Au hasard » sur
     * lireproust.fr. Le générateur est injectable pour les tests.
     */
    override fun randomSection(random: Random): TableOfContentsEntry? {
        val count = sectionCount()
        if (count == 0) return null
        return sectionByNumber(random.nextInt(count) + 1)
    }

    /** Section de numéro global donné (1 à 541), ancrée sur son premier paragraphe. */
    fun sectionByNumber(number: Int): TableOfContentsEntry? = database.query(
        """
        SELECT s.id, s.display_number, s.word_count, s.incipit, s.volume_id,
               (
                   SELECT MIN(p.ordinal)
                   FROM passage p
                   WHERE p.volume_id = s.volume_id AND p.section_id = s.id AND p.block_type = 'paragraph'
               )
        FROM section s
        WHERE s.number = ?
        LIMIT 1
        """.trimIndent(),
        listOf(number.toString()),
    ) { cursor ->
        if (!cursor.moveToFirst() || cursor.isNull(5)) return@query null
        TableOfContentsEntry(
            volumeId = cursor.getString(4),
            ordinal = cursor.getInt(5),
            title = sectionTitle(
                displayNumber = cursor.getString(1),
                wordCount = cursor.getInt(2),
                incipit = cursor.getString(3),
            ),
            level = SECTION_LEVEL,
            sectionId = cursor.getString(0),
        )
    }

    /** Nombre de caractères qui précèdent chaque ordinal du volume (calculé en une seule requête). */
    private fun characterPrefix(volumeId: String): IntArray = database.query(
        """
        SELECT ordinal, LENGTH(display_text)
        FROM passage
        WHERE volume_id = ?
        ORDER BY ordinal
        """.trimIndent(),
        listOf(volumeId),
    ) { cursor ->
        val lengths = ArrayList<Int>()
        while (cursor.moveToNext()) lengths.add(cursor.getInt(1))
        val prefix = IntArray(lengths.size + 1)
        lengths.forEachIndexed { index, length -> prefix[index + 1] = prefix[index] + length }
        prefix
    }

    /**
     * Volume, section, paragraphe (identifiants de lireproust.fr) et premiers mots à l'ancrage :
     * de quoi décrire un signet. Pour un titre, le paragraphe retenu est le suivant.
     */
    override fun anchorContext(anchor: TextAnchor): AnchorContext? = database.query(
        """
        SELECT p.display_text, s.id, s.display_number, v.position, v.title,
               (
                   SELECT q.paragraph_id
                   FROM passage q
                   WHERE q.volume_id = p.volume_id AND q.ordinal >= p.ordinal AND q.paragraph_id IS NOT NULL
                   ORDER BY q.ordinal
                   LIMIT 1
               )
        FROM passage p
        JOIN volume v ON v.id = p.volume_id
        LEFT JOIN section s ON s.id = p.section_id
        WHERE p.volume_id = ? AND p.ordinal = ?
        LIMIT 1
        """.trimIndent(),
        listOf(anchor.volumeId, anchor.ordinal.toString()),
    ) { cursor ->
        if (!cursor.moveToFirst()) return@query null
        AnchorContext(
            volumePosition = cursor.getInt(3),
            volumeTitle = cursor.getString(4),
            sectionId = if (cursor.isNull(1)) null else cursor.getString(1),
            sectionNumber = if (cursor.isNull(2)) null else cursor.getString(2),
            paragraphId = if (cursor.isNull(5)) null else cursor.getString(5),
            incipit = bookmarkIncipit(cursor.getString(0), anchor.characterOffset),
        )
    }

    /** Ordinal, dans le volume, du paragraphe identifié comme sur lireproust.fr (`t1-p0002`). */
    fun ordinalOfParagraph(volumeId: String, paragraphId: String): Int? = database.query(
        """
        SELECT ordinal
        FROM passage
        WHERE volume_id = ? AND paragraph_id = ?
        LIMIT 1
        """.trimIndent(),
        listOf(volumeId, paragraphId),
    ) { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else null }

    override fun countCharactersBefore(volumeId: String, ordinal: Int): Int = database.query(
        """
        SELECT COALESCE(SUM(LENGTH(display_text)), 0)
        FROM passage
        WHERE volume_id = ? AND ordinal < ?
        """.trimIndent(),
        listOf(volumeId, ordinal.toString()),
    ) { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(0) else 0
    }

    override fun search(
        rawQuery: String,
        limit: Int,
        volumeId: String?,
        exactPhrase: Boolean,
    ): List<SearchResult> {
        val query = SearchQuery.ftsQuery(rawQuery, exactPhrase) ?: return emptyList()

        val volumeClause = if (volumeId == null) "" else "AND p.volume_id = ?"
        val arguments = buildList {
            add(query)
            if (volumeId != null) add(volumeId)
            add(limit.toString())
        }
        return database.query(
            """
            SELECT p.rowid, p.stable_id, p.volume_id, p.ordinal, p.block_type,
                   p.heading_level, p.display_text, v.title
            FROM passage_fts f
            JOIN passage p ON p.rowid = f.docid
            JOIN volume v ON v.id = p.volume_id
            WHERE passage_fts MATCH ?
            $volumeClause
            ORDER BY v.position, p.ordinal
            LIMIT ?
            """.trimIndent(),
            arguments,
        ) { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val passage = cursor.toPassage()
                    val match = SearchQuery.matchRange(passage.text, rawQuery, exactPhrase)
                    // FTS ne voit pas la ponctuation : « je me » y trouve aussi « je, me ».
                    // En expression exacte, seuls les passages qui la contiennent telle quelle restent.
                    if (exactPhrase && match == null) continue
                    add(
                        SearchResult(
                            passage = passage,
                            volumeTitle = cursor.getString(7),
                            matchCharacterOffset = match?.first ?: 0,
                            matchLength = match?.let { it.last - it.first + 1 } ?: 0,
                        ),
                    )
                }
            }
        }
    }

    private fun readPassages(cursor: SqlCursor): List<Passage> = buildList {
        while (cursor.moveToNext()) add(cursor.toPassage())
    }

    private fun SqlCursor.toPassage(): Passage = Passage(
        rowId = getLong(0),
        stableId = getString(1),
        volumeId = getString(2),
        ordinal = getInt(3),
        blockType = getString(4),
        headingLevel = if (isNull(5)) null else getInt(5),
        text = getString(6),
    )

    private companion object {
        const val SECTION_LEVEL = 3
        const val WINDOW_MAX_PASSAGES = 60
        const val WINDOW_MIN_CHARACTERS = 6_000
    }
}

/** Connexion SQLite minimale fournie par chaque système. */
interface SqlDatabase {
    /** Exécute [sql] avec les [arguments] liés dans l'ordre, et lit le résultat avec [read]. */
    fun <T> query(sql: String, arguments: List<String>, read: (SqlCursor) -> T): T
}

/** Curseur positionné avant la première ligne ; colonnes numérotées à partir de 0. */
interface SqlCursor {
    fun moveToNext(): Boolean
    fun isNull(column: Int): Boolean
    fun getString(column: Int): String
    fun getLong(column: Int): Long
    fun getInt(column: Int): Int = getLong(column).toInt()
}

/** Première ligne, si elle existe. */
fun SqlCursor.moveToFirst(): Boolean = moveToNext()

/** Vitesse de lecture retenue par lireproust.fr pour afficher la durée d'une section. */
const val WORDS_PER_MINUTE = 220

fun readingMinutes(wordCount: Int): Int =
    maxOf(1, (wordCount / WORDS_PER_MINUTE.toFloat()).roundToInt())

/** Intitulé d'une section au sommaire : « Section 001 · 2 215 mots · 10 min — premiers mots… ». */
fun sectionTitle(displayNumber: String, wordCount: Int, incipit: String): String {
    val words = groupThousands(wordCount)
    val opening = incipit.trim().replace(Regex("\\s+"), " ").let { text ->
        if (text.length <= INCIPIT_LENGTH) text else text.take(INCIPIT_LENGTH).substringBeforeLast(' ') + "…"
    }
    return "Section $displayNumber · $words mots · ${readingMinutes(wordCount)} min — $opening"
}

/** Milliers séparés par une espace fine insécable, comme en typographie française. */
fun groupThousands(value: Int): String {
    val digits = kotlin.math.abs(value.toLong()).toString()
    val grouped = digits.reversed().chunked(3).joinToString("\u202f").reversed()
    return if (value < 0) "-$grouped" else grouped
}

private const val INCIPIT_LENGTH = 90

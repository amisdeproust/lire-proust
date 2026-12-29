package fr.samp.proustreader.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Signets enregistrés sur l'appareil seulement (stockage clé-valeur `reader_bookmarks`, clé
 * `state`). Le format est le tableau `items` de l'API `/reperes` du site ; les suppressions sont
 * conservées (`deleted`) comme sur le site, pour une fusion future. Voir l'ADR 0006.
 *
 * [now] donne l'instant courant au format ISO 8601 (remplaçable par les tests).
 */
@OptIn(ExperimentalTime::class)
class KeyValueBookmarkStore(
    private val store: KeyValueStore,
    private val now: () -> String = { Clock.System.now().toString() },
) : BookmarkRepository {
    private val lock = PlatformLock()

    override fun list(): List<Bookmark> = lock.withLock { readItems().inReadingOrder() }

    override fun needsLayoutMigration(): Boolean = store.getInt(KEY_CORPUS_LAYOUT, 0) < CORPUS_LAYOUT

    /** L'identifiant d'un signet contient son ordinal : il est recalculé avec lui. */
    override fun migrateLayout(convert: OrdinalConversion) = lock.withLock {
        val fromLayout = store.getInt(KEY_CORPUS_LAYOUT, 0)
        if (fromLayout >= CORPUS_LAYOUT) return@withLock
        val items = readItems()
        if (items.isNotEmpty()) {
            val converted = items.map { bookmark ->
                val ordinal = convert(bookmark.anchor.volumeId, bookmark.anchor.ordinal, fromLayout)
                    ?: return@map bookmark
                val anchor = bookmark.anchor.copy(ordinal = ordinal)
                bookmark.copy(clientId = bookmarkClientId(anchor), anchor = anchor)
            }
            write(converted, readDeleted())
        }
        store.edit { putInt(KEY_CORPUS_LAYOUT, CORPUS_LAYOUT) }
    }

    override fun add(anchor: TextAnchor, context: AnchorContext, heading: String?): List<Bookmark> =
        add(anchor, context, heading, now())

    override fun remove(clientIds: Collection<String>): List<Bookmark> = remove(clientIds, now())

    /** Ajoute (ou remplace) le signet à l'instant [timestamp] ; renvoie la liste à jour. */
    fun add(anchor: TextAnchor, context: AnchorContext, heading: String?, timestamp: String): List<Bookmark> =
        lock.withLock {
            val clientId = bookmarkClientId(anchor)
            val items = readItems()
            val existing = items.firstOrNull { it.clientId == clientId }
            val bookmark = Bookmark(
                clientId = clientId,
                anchor = anchor,
                volumePosition = context.volumePosition,
                volumeTitle = context.volumeTitle,
                sectionId = context.sectionId,
                sectionNumber = context.sectionNumber,
                paragraphId = context.paragraphId,
                heading = heading,
                incipit = context.incipit,
                savedAt = existing?.savedAt ?: timestamp,
                updatedAt = timestamp,
            )
            val updated = items.filterNot { it.clientId == clientId } + bookmark
            write(updated, readDeleted().filterKeys { it != clientId })
            updated.inReadingOrder()
        }

    /** Retire les signets indiqués à l'instant [timestamp] ; renvoie la liste à jour. */
    fun remove(clientIds: Collection<String>, timestamp: String): List<Bookmark> = lock.withLock {
        if (clientIds.isEmpty()) return@withLock readItems().inReadingOrder()
        val items = readItems()
        val removed = items.filter { it.clientId in clientIds }.map { it.clientId }
        val remaining = items.filterNot { it.clientId in clientIds }
        val deleted = readDeleted().toMutableMap()
        removed.forEach { deleted[it] = timestamp }
        write(
            remaining,
            deleted.entries.sortedBy { it.value }.takeLast(MAX_TOMBSTONES).associate { it.key to it.value },
        )
        remaining.inReadingOrder()
    }

    private fun state(): JsonObject? = store.getString(KEY_STATE)?.let(::parseJsonOrNull) as? JsonObject

    private fun readItems(): List<Bookmark> {
        val items = state()?.optArray("items") ?: return emptyList()
        return items.mapNotNull { element -> runCatching { decodeItem(element as JsonObject) }.getOrNull() }
    }

    private fun readDeleted(): Map<String, String> {
        val deleted = state()?.optArray("deleted") ?: return emptyMap()
        return buildMap {
            deleted.forEach { element ->
                val entry = element as? JsonObject ?: return@forEach
                val id = entry.optString("client_id")
                if (id.isNotBlank()) put(id, entry.optString("deleted_at"))
            }
        }
    }

    private fun write(items: List<Bookmark>, deleted: Map<String, String>) {
        val state = buildJsonObject {
            put("version", FORMAT_VERSION)
            put("items", JsonArray(items.map(::encodeItem)))
            put(
                "deleted",
                buildJsonArray {
                    deleted.forEach { (id, at) ->
                        add(buildJsonObject { put("client_id", id); put("deleted_at", at) })
                    }
                },
            )
        }
        store.edit { putString(KEY_STATE, state.toString()) }
    }

    private fun encodeItem(bookmark: Bookmark): JsonObject = buildJsonObject {
        put("client_id", bookmark.clientId)
        put("kind", "bookmark")
        put("updated_at", bookmark.updatedAt)
        put(
            "payload",
            buildJsonObject {
                put("section", stringOrNull(bookmark.sectionId))
                put("volume", bookmark.volumePosition)
                put("paragraph", stringOrNull(bookmark.paragraphId))
                put("displayNumber", stringOrNull(bookmark.sectionNumber))
                put("heading", stringOrNull(bookmark.heading))
                put("volumeTitle", bookmark.volumeTitle)
                put("incipit", bookmark.incipit)
                put("savedAt", bookmark.savedAt)
                put("updatedAt", bookmark.updatedAt)
                put(
                    "anchor",
                    buildJsonObject {
                        put("volumeId", bookmark.anchor.volumeId)
                        put("ordinal", bookmark.anchor.ordinal)
                        put("characterOffset", bookmark.anchor.characterOffset)
                    },
                )
            },
        )
    }

    private fun decodeItem(item: JsonObject): Bookmark? {
        if (item.optString("kind") != "bookmark") return null
        val payload = item.optObject("payload") ?: return null
        val anchor = payload.optObject("anchor") ?: return null
        return Bookmark(
            clientId = item.nullableString("client_id") ?: return null,
            anchor = TextAnchor(
                volumeId = anchor.nullableString("volumeId") ?: return null,
                ordinal = (anchor.primitive("ordinal") ?: return null).content.toInt().coerceAtLeast(0),
                characterOffset = (anchor.primitive("characterOffset") ?: return null).content.toInt().coerceAtLeast(0),
            ),
            volumePosition = payload.optInt("volume"),
            volumeTitle = payload.optString("volumeTitle"),
            sectionId = payload.nullableString("section")?.takeIf { it.isNotBlank() },
            sectionNumber = payload.nullableString("displayNumber")?.takeIf { it.isNotBlank() },
            paragraphId = payload.nullableString("paragraph")?.takeIf { it.isNotBlank() },
            heading = payload.nullableString("heading")?.takeIf { it.isNotBlank() },
            incipit = payload.optString("incipit"),
            savedAt = payload.optString("savedAt"),
            updatedAt = item.nullableString("updated_at") ?: payload.optString("updatedAt"),
        )
    }

    companion object {
        const val STORE_NAME = "reader_bookmarks"
        const val KEY_CORPUS_LAYOUT = "corpus_layout"
        private const val KEY_STATE = "state"
        private const val FORMAT_VERSION = 1
        private const val MAX_TOMBSTONES = 1000
    }
}

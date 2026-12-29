package fr.samp.proustreader.data

import android.content.Context
import java.time.Instant

/**
 * Signets sur Android (fichier `reader_bookmarks` des SharedPreferences, inclus dans la
 * sauvegarde avec les réglages, ADR 0005 et 0006). Format et règles : [KeyValueBookmarkStore].
 */
class BookmarkStore(context: Context) : BookmarkRepository {
    private val store = KeyValueBookmarkStore(SharedPreferencesStore(context, KeyValueBookmarkStore.STORE_NAME))

    override fun list(): List<Bookmark> = store.list()

    override fun needsLayoutMigration(): Boolean = store.needsLayoutMigration()

    override fun migrateLayout(convert: OrdinalConversion) = store.migrateLayout(convert)

    override fun add(anchor: TextAnchor, context: AnchorContext, heading: String?): List<Bookmark> =
        store.add(anchor, context, heading)

    override fun remove(clientIds: Collection<String>): List<Bookmark> = store.remove(clientIds)

    fun add(anchor: TextAnchor, context: AnchorContext, heading: String?, now: Instant): List<Bookmark> =
        store.add(anchor, context, heading, now.toString())

    fun remove(clientIds: Collection<String>, now: Instant): List<Bookmark> = store.remove(clientIds, now.toString())
}

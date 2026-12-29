package fr.samp.proustreader.data

import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant

class BookmarkStoreInstrumentedTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val repository = CorpusRepository(context)

    @Before
    @After
    fun clear() {
        context.getSharedPreferences("reader_bookmarks", 0).edit().clear().commit()
    }

    @Test
    fun bookmarksArePersistedInReadingOrderAndRemoved() {
        val later = TextAnchor("guermantes", 40, 12)
        val earlier = TextAnchor("swann", repository.ordinalOfParagraph("swann", "t1-p0002")!!, 0)
        val store = BookmarkStore(context)
        store.add(later, repository.anchorContext(later)!!, heading = null, now = Instant.parse("2026-11-26T08:00:00Z"))
        store.add(earlier, repository.anchorContext(earlier)!!, heading = "Combray", now = Instant.parse("2026-11-26T08:01:00Z"))

        val reloaded = BookmarkStore(context).list()
        assertEquals(listOf(earlier, later), reloaded.map { it.anchor })
        val first = reloaded.first()
        assertEquals(1, first.volumePosition)
        assertEquals("t1-s001", first.sectionId)
        assertEquals("001", first.sectionNumber)
        assertEquals("t1-p0002", first.paragraphId)
        assertEquals("Combray", first.heading)
        assertTrue(first.incipit, first.incipit.startsWith("Longtemps"))

        val remaining = BookmarkStore(context).remove(listOf(first.clientId), now = Instant.parse("2026-11-26T08:02:00Z"))
        assertEquals(listOf(later), remaining.map { it.anchor })
        assertEquals(listOf(later), BookmarkStore(context).list().map { it.anchor })

        // Format d'échange du site : items {client_id, kind, payload, updated_at} et suppressions conservées.
        val state = JSONObject(context.getSharedPreferences("reader_bookmarks", 0).getString("state", null)!!)
        val item = state.getJSONArray("items").getJSONObject(0)
        assertEquals("bookmark", item.getString("kind"))
        assertTrue(item.getString("client_id").matches(Regex("^[A-Za-z0-9._:-]{1,64}$")))
        assertEquals(3, item.getJSONObject("payload").getInt("volume"))
        assertEquals(first.clientId, state.getJSONArray("deleted").getJSONObject(0).getString("client_id"))
    }

    @Test
    fun addingTheSameAnchorTwiceKeepsOneBookmarkAndItsCreationDate() {
        val anchor = TextAnchor("swann", 10, 5)
        val store = BookmarkStore(context)
        store.add(anchor, repository.anchorContext(anchor)!!, null, Instant.parse("2026-11-26T08:00:00Z"))
        val again = store.add(anchor, repository.anchorContext(anchor)!!, null, Instant.parse("2026-11-26T09:00:00Z"))
        assertEquals(1, again.size)
        assertEquals("2026-11-26T08:00:00Z", again.single().savedAt)
        assertEquals("2026-11-26T09:00:00Z", again.single().updatedAt)
    }

    @Test
    fun damagedStateIsIgnoredWithoutCrashing() {
        context.getSharedPreferences("reader_bookmarks", 0).edit().putString("state", "{pas du json").commit()
        assertEquals(emptyList<Bookmark>(), BookmarkStore(context).list())
    }
}

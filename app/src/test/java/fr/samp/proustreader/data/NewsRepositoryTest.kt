package fr.samp.proustreader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class NewsRepositoryTest {
    private class MemoryStore(var state: NewsState = NewsState()) : NewsStateStore {
        override fun read() = state
        override fun write(state: NewsState) { this.state = state }
    }

    private class ScriptedFetcher(vararg results: NewsFetchResult) : NewsFetcher {
        val queue = ArrayDeque(results.toList())
        val calls = mutableListOf<Pair<String?, String?>>()
        override fun fetch(etag: String?, lastModified: String?): NewsFetchResult {
            calls += etag to lastModified
            return queue.removeFirst()
        }
    }

    private var now = Instant.parse("2026-12-02T12:00:00Z").toEpochMilli()
    private val hour = 60L * 60 * 1000

    private fun feed(vararg ids: Pair<String, Boolean>) = """{"schema_version":1,"items":[${
        ids.joinToString(",") { (id, important) ->
            """{"id":"$id","published_at":"2026-12-01T09:00:00Z","importance":"${if (important) "important" else "normal"}","title":"Titre $id","summary":"","url":null}"""
        }
    }]}"""

    @Test
    fun firstOpeningFetchesThenWaitsADay() {
        val store = MemoryStore()
        val fetcher = ScriptedFetcher(
            NewsFetchResult.Updated(feed("a" to true, "b" to false), "\"v1\"", "Tue, 01 Dec 2026 09:00:00 GMT"),
            NewsFetchResult.NotModified,
        )
        val repository = NewsRepository(store, fetcher) { now }

        val first = repository.refreshIfDue()!!
        assertEquals(listOf("a", "b"), first.items.map { it.id })
        assertEquals("a", first.bannerItem?.id)
        assertEquals(setOf("a", "b"), first.unreadIds)
        assertEquals(null to null, fetcher.calls.single())

        now += 23 * hour
        assertNull("Pas de nouvelle requête avant 24 heures.", repository.refreshIfDue())

        now += 2 * hour
        assertNotNull(repository.refreshIfDue())
        assertEquals("\"v1\"" to "Tue, 01 Dec 2026 09:00:00 GMT", fetcher.calls.last())
        assertEquals(2, fetcher.calls.size)
        assertEquals(listOf("a", "b"), repository.current().items.map { it.id })
    }

    @Test
    fun failureKeepsTheCacheAndRetriesAfterAnHour() {
        val store = MemoryStore()
        val fetcher = ScriptedFetcher(
            NewsFetchResult.Updated(feed("a" to false), null, null),
            NewsFetchResult.Failed("hors ligne"),
            NewsFetchResult.Updated("<html>maintenance</html>", null, null),
            NewsFetchResult.Updated(feed("c" to false), null, null),
        )
        val repository = NewsRepository(store, fetcher) { now }
        repository.refreshIfDue()

        now += 25 * hour
        assertEquals(listOf("a"), repository.refreshIfDue()!!.items.map { it.id })
        now += 30 * 60 * 1000
        assertNull(repository.refreshIfDue())
        now += 31 * 60 * 1000
        // Fichier illisible : l'ancienne liste reste affichée.
        assertEquals(listOf("a"), repository.refreshIfDue()!!.items.map { it.id })
        now += hour
        assertEquals(listOf("c"), repository.refreshIfDue()!!.items.map { it.id })
        assertEquals(4, fetcher.calls.size)
    }

    @Test
    fun seenItemsStaySeenAndBannerDisappears() {
        val store = MemoryStore()
        val repository = NewsRepository(
            store,
            ScriptedFetcher(
                NewsFetchResult.Updated(feed("a" to true), null, null),
                NewsFetchResult.Updated(feed("b" to true, "a" to true), null, null),
            ),
        ) { now }
        repository.refreshIfDue()
        val seen = repository.markSeen(listOf("a"))
        assertNull(seen.bannerItem)
        assertTrue(seen.unreadIds.isEmpty())

        now += 25 * hour
        val refreshed = repository.refreshIfDue()!!
        assertEquals("b", refreshed.bannerItem?.id)
        assertEquals(setOf("b"), refreshed.unreadIds)
    }

    @Test
    fun withdrawnItemsAreForgotten() {
        val store = MemoryStore()
        val repository = NewsRepository(
            store,
            ScriptedFetcher(
                NewsFetchResult.Updated(feed("a" to false, "b" to false), null, null),
                NewsFetchResult.Updated(feed("b" to false), null, null),
            ),
        ) { now }
        repository.refreshIfDue()
        repository.markSeen(listOf("a", "b"))
        now += 25 * hour
        repository.refreshIfDue()
        assertEquals(setOf("b"), store.state.seenIds)
    }

    @Test
    fun aClockSetBackDoesNotBlockNewsForever() {
        val store = MemoryStore(NewsState(nextCheckAtMillis = now + 400 * hour))
        val fetcher = ScriptedFetcher(NewsFetchResult.NotModified)
        assertNotNull(NewsRepository(store, fetcher) { now }.refreshIfDue())
        assertEquals(1, fetcher.calls.size)
    }

    @Test
    fun conditionalHeadersAreOnlySentWithACachedFeed() {
        val store = MemoryStore(NewsState(etag = "\"orphelin\"", lastModified = "hier"))
        val fetcher = ScriptedFetcher(NewsFetchResult.NotModified)
        NewsRepository(store, fetcher) { now }.refreshIfDue()
        assertEquals(null to null, fetcher.calls.single())
    }
}

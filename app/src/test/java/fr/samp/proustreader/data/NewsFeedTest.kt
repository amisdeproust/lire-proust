package fr.samp.proustreader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class NewsFeedTest {
    private val now = Instant.parse("2026-12-02T12:00:00Z").toEpochMilli()

    private fun item(
        id: String = "a",
        published: String = "2026-12-01T09:00:00Z",
        expires: String? = null,
        importance: String = "normal",
        title: String = "Titre",
        summary: String = "Résumé",
        url: String? = "https://www.amisdeproust.fr/actualites/a",
    ): String {
        fun quoted(value: String?) = value?.let { "\"$it\"" } ?: "null"
        return """{"id":"$id","published_at":"$published","expires_at":${quoted(expires)},
            "importance":"$importance","title":"$title","summary":"$summary","url":${quoted(url)}}"""
    }

    private fun feed(vararg items: String, version: Int = 1) =
        """{"schema_version":$version,"generated_at":"2026-12-02T10:00:00Z","items":[${items.joinToString(",")}]}"""

    @Test
    fun readsAValidFeedNewestFirst() {
        val items = NewsFeed.parse(
            feed(
                item(id = "ancienne", published = "2026-11-01T09:00:00Z"),
                item(id = "recente", published = "2026-12-01T09:00:00Z", importance = "important"),
            ),
            now,
        )!!
        assertEquals(listOf("recente", "ancienne"), items.map { it.id })
        assertTrue(items[0].important)
        assertFalse(items[1].important)
        assertEquals("https://www.amisdeproust.fr/actualites/a", items[0].url)
        assertEquals(Instant.parse("2026-12-01T09:00:00Z").toEpochMilli(), items[0].publishedAtMillis)
    }

    @Test
    fun expiredItemsAreHidden() {
        val items = NewsFeed.parse(
            feed(
                item(id = "expiree", expires = "2026-12-02T11:59:59Z"),
                item(id = "valide", expires = "2026-12-02T12:00:01Z"),
            ),
            now,
        )!!
        assertEquals(listOf("valide"), items.map { it.id })
    }

    @Test
    fun invalidItemsAreSkippedOneByOne() {
        val items = NewsFeed.parse(
            feed(
                item(id = "identifiant invalide"),
                item(id = "sans-titre", title = "   "),
                item(id = "date-invalide", published = "hier"),
                item(id = "bon"),
                "42",
            ),
            now,
        )!!
        assertEquals(listOf("bon"), items.map { it.id })
    }

    @Test
    fun linksOutsideTheSampSiteAreDropped() {
        val items = NewsFeed.parse(
            feed(
                item(id = "externe", url = "https://exemple.com/piege"),
                item(id = "clair", url = "http://www.amisdeproust.fr/actualites"),
                item(id = "sosie", url = "https://www.amisdeproust.fr.exemple.com/"),
                item(id = "sans-lien", url = null),
            ),
            now,
        )!!
        assertTrue(items.all { it.url == null })
        assertEquals(4, items.size)
    }

    @Test
    fun unreadableFilesAreRejectedButUnknownVersionsAreEmpty() {
        assertNull(NewsFeed.parse("<html>erreur</html>", now))
        assertNull(NewsFeed.parse("""{"items":[]}""", now))
        assertNull(NewsFeed.parse("""{"schema_version":1}""", now))
        assertEquals(emptyList<NewsItem>(), NewsFeed.parse(feed(item(), version = 2), now))
        assertEquals(emptyList<NewsItem>(), NewsFeed.parse(feed(), now))
    }

    @Test
    fun keepsAtMostTwentyItemsAndNoDuplicates() {
        val many = (1..30).map { item(id = "n$it", published = "2026-11-%02dT09:00:00Z".format(it.coerceAtMost(28))) }
        val items = NewsFeed.parse(feed(*(many + item(id = "n1")).toTypedArray()), now)!!
        assertEquals(NewsFeed.MAX_ITEMS, items.size)
        assertEquals(items.size, items.map { it.id }.toSet().size)
    }

    @Test
    fun acceptsOffsetsAsWellAsUtc() {
        assertEquals(
            Instant.parse("2026-12-01T08:00:00Z").toEpochMilli(),
            NewsFeed.parseInstant("2026-12-01T09:00:00+01:00"),
        )
        assertNull(NewsFeed.parseInstant(""))
    }

    @Test
    fun textIsCleanedAndTruncatedSafely() {
        assertEquals("Le BMP n° 76", NewsFeed.cleanText("  Le\tBMP\u0007  n° 76 \n", 100, keepLineBreaks = false))
        assertEquals("Un\n\nDeux", NewsFeed.cleanText("Un\r\n\r\n\r\n\r\nDeux", 100, keepLineBreaks = true))
        // Espace insécable conservée devant le deux-points.
        assertEquals("Note : lire", NewsFeed.cleanText("Note : lire", 100, keepLineBreaks = false))
        val truncated = NewsFeed.cleanText("a".repeat(500), NewsFeed.MAX_SUMMARY_LENGTH, keepLineBreaks = true)
        assertEquals(NewsFeed.MAX_SUMMARY_LENGTH, truncated.length)
        assertTrue(truncated.endsWith("…"))
        // Jamais de moitié de paire de substitution à la coupure.
        val emoji = "a".repeat(8) + "📖" + "bbbb"
        val cut = NewsFeed.cleanText(emoji, 10, keepLineBreaks = false)
        assertEquals("aaaaaaaa…", cut)
    }
}

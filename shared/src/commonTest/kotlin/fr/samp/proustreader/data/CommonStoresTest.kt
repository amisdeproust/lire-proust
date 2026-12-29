package fr.samp.proustreader.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommonStoresTest {
    private val context = AnchorContext(
        volumePosition = 1,
        volumeTitle = "Du côté de chez Swann",
        sectionId = "t1-s001",
        sectionNumber = "001",
        paragraphId = null,
        incipit = "Longtemps, je me suis couché de bonne heure…",
    )

    @Test
    fun bookmarksSurviveAReloadInTheSiteFormat() {
        val memory = MemoryKeyValueStore()
        val store = KeyValueBookmarkStore(memory) { "2026-12-16T08:00:00Z" }
        val later = TextAnchor("swann", 12, 40)
        val first = TextAnchor("swann", 3, 0)
        store.add(later, context, "Combray")
        store.add(first, context, null)
        val reloaded = KeyValueBookmarkStore(memory).list()
        assertEquals(listOf(first, later), reloaded.map { it.anchor })
        assertEquals("Combray", reloaded.last().heading)
        assertNull(reloaded.first().heading)
        assertNull(reloaded.first().paragraphId)
        val raw = memory.getString("state")!!
        assertTrue(raw.contains("\"kind\":\"bookmark\"") && raw.contains("\"section\":\"t1-s001\""), raw)

        val remaining = store.remove(listOf(reloaded.first().clientId), "2026-12-16T09:00:00Z")
        assertEquals(listOf(later), remaining.map { it.anchor })
        assertTrue(memory.getString("state")!!.contains("\"deleted_at\":\"2026-12-16T09:00:00Z\""))
    }

    @Test
    fun settingsAreBoundedAndRestored() {
        val memory = MemoryKeyValueStore()
        val settings = KeyValueReaderSettings(memory)
        assertEquals(ReadingMode.Paginated, settings.read().readingMode)
        settings.savePosition("guermantes", 7, 120, ReadingMode.Continuous)
        settings.saveTypography(TypographySettings(fontSizeSp = 22f))
        settings.saveAmbiance(ReaderAmbiance.Night)
        memory.values["line_height"] = 9f
        val restored = settings.read()
        assertEquals("guermantes", restored.volumeId)
        assertEquals(7, restored.ordinal)
        assertEquals(120, restored.characterOffset)
        assertEquals(ReadingMode.Continuous, restored.readingMode)
        assertEquals(22f, restored.typography.fontSizeSp)
        assertEquals(2f, restored.typography.lineHeightMultiplier)
        assertEquals(ReaderAmbiance.Night, restored.ambiance)
    }

    @Test
    fun positionAndBookmarksFollowTheirTextWhenPassagesAreAdded() {
        // Deux passages ajoutés avant l'ancien ordinal 7 ; le passage 900 n'existait pas.
        val convert: OrdinalConversion = { _, ordinal, _ -> if (ordinal == 900) null else ordinal + 2 }
        val settingsMemory = MemoryKeyValueStore()
        val settings = KeyValueReaderSettings(settingsMemory)
        settings.savePosition("swann", 7, 120, ReadingMode.Paginated)
        assertTrue(settings.needsLayoutMigration())
        settings.migrateLayout(convert)
        assertEquals(9, settings.read().ordinal)
        assertEquals(120, settings.read().characterOffset)
        assertTrue(!settings.needsLayoutMigration())
        settings.migrateLayout(convert)
        assertEquals(9, settings.read().ordinal)

        val memory = MemoryKeyValueStore()
        val bookmarks = KeyValueBookmarkStore(memory) { "2026-12-16T08:00:00Z" }
        bookmarks.add(TextAnchor("swann", 7, 40), context, "Combray")
        bookmarks.add(TextAnchor("swann", 9, 40), context, null)
        bookmarks.add(TextAnchor("swann", 900, 0), context, null)
        bookmarks.migrateLayout(convert)
        val moved = bookmarks.list()
        assertEquals(listOf(9, 11, 900), moved.map { it.anchor.ordinal })
        assertEquals(moved.map { bookmarkClientId(it.anchor) }, moved.map { it.clientId })
        assertTrue(!bookmarks.needsLayoutMigration())
        // Marquer de nouveau une page déjà marquée ne crée pas de double.
        assertEquals(3, bookmarks.add(TextAnchor("swann", 9, 40), context, null).size)
    }

    @Test
    fun aPositionAtTheVeryBeginningStaysAtTheBeginning() {
        val settings = KeyValueReaderSettings(MemoryKeyValueStore())
        settings.savePosition("guermantes", 0, 0, ReadingMode.Paginated)
        settings.migrateLayout { _, ordinal, _ -> ordinal + 1 }
        assertEquals(0, settings.read().ordinal)
    }

    @Test
    fun newsStateKeepsSeenIdsAsAJsonArray() {
        val memory = MemoryKeyValueStore()
        val store = KeyValueNewsStateStore(memory)
        store.write(NewsState(feedJson = "{}", etag = "\"e\"", nextCheckAtMillis = 42L, seenIds = setOf("b", "a")))
        assertEquals("[\"a\",\"b\"]", memory.getString("seen"))
        assertEquals(NewsState(feedJson = "{}", etag = "\"e\"", nextCheckAtMillis = 42L, seenIds = setOf("a", "b")), store.read())
    }

    @Test
    fun feedOffsetsAreParsed() {
        assertEquals(1_796_112_000_000L, NewsFeed.parseInstant("2026-12-01T09:00:00+01:00"))
        assertNull(NewsFeed.parseInstant("hier"))
    }

    @Test
    fun sectionTitlesUseFrenchThousands() {
        assertEquals("2 215", groupThousands(2215))
        assertEquals("950", groupThousands(950))
        assertEquals(10, readingMinutes(2215))
        assertTrue(sectionTitle("001", 2215, "Longtemps").startsWith("Section 001 · 2 215 mots · 10 min — Longtemps"))
    }
}

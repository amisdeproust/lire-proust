package fr.samp.proustreader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderAmbianceTest {
    @Test
    fun systemFollowsTheDarkModeOfAndroid() {
        assertEquals(ReaderAmbiance.Night, ReaderAmbiance.System.resolved(systemInDarkTheme = true))
        assertEquals(ReaderAmbiance.Ivory, ReaderAmbiance.System.resolved(systemInDarkTheme = false))
        assertTrue(ReaderAmbiance.System.isDark(systemInDarkTheme = true))
        assertFalse(ReaderAmbiance.System.isDark(systemInDarkTheme = false))
    }

    @Test
    fun explicitAmbiancesIgnoreTheSystem() {
        listOf(true, false).forEach { dark ->
            assertEquals(ReaderAmbiance.Sepia, ReaderAmbiance.Sepia.resolved(dark))
            assertTrue(ReaderAmbiance.Night.isDark(dark))
            assertFalse(ReaderAmbiance.Ivory.isDark(dark))
            assertFalse(ReaderAmbiance.Sepia.isDark(dark))
        }
    }
}

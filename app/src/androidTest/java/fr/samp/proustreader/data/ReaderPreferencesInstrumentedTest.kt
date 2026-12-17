package fr.samp.proustreader.data

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderPreferencesInstrumentedTest {
    @Test
    fun positionModeAndTypographySurviveAReaderRestart() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences("reader_preferences", 0).edit().clear().commit()
        val preferences = ReaderPreferences(context)
        val expectedTypography = TypographySettings(
            fontSizeSp = 23f,
            lineHeightMultiplier = 1.65f,
            horizontalMarginDp = 30f,
            paragraphSpacingDp = 12f,
            firstLineIndentEm = 1.1f,
            justified = false,
            hyphenation = false,
        )

        preferences.savePosition(
            volumeId = "volume-test",
            ordinal = 42,
            characterOffset = 137,
            readingMode = ReadingMode.Continuous,
        )
        preferences.saveTypography(expectedTypography)

        val restored = ReaderPreferences(context).read()
        assertEquals("volume-test", restored.volumeId)
        assertEquals(42, restored.ordinal)
        assertEquals(137, restored.characterOffset)
        assertEquals(ReadingMode.Continuous, restored.readingMode)
        assertEquals(expectedTypography.fontSizeSp, restored.typography.fontSizeSp)
        assertEquals(expectedTypography.lineHeightMultiplier, restored.typography.lineHeightMultiplier)
        assertEquals(expectedTypography.horizontalMarginDp, restored.typography.horizontalMarginDp)
        assertEquals(expectedTypography.paragraphSpacingDp, restored.typography.paragraphSpacingDp)
        assertEquals(expectedTypography.firstLineIndentEm, restored.typography.firstLineIndentEm)
        assertFalse(restored.typography.justified)
        assertFalse(restored.typography.hyphenation)
        assertTrue(context.getSharedPreferences("reader_preferences", 0).edit().clear().commit())
    }
}

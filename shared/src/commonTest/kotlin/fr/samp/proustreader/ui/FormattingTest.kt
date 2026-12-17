package fr.samp.proustreader.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class FormattingTest {
    @Test
    fun decimalsUseTheFrenchComma() {
        assertEquals("1,52", formatFrenchDecimal(1.52f, 2))
        assertEquals("0,0", formatFrenchDecimal(0f, 1))
        assertEquals("9,9", formatFrenchDecimal(9.94f, 1))
        assertEquals("10,0", formatFrenchDecimal(9.96f, 1))
    }

    @Test
    fun volumeProgressLabelKeepsItsWording() {
        assertEquals("Début du volume", volumeProgressLabel(0f))
        assertEquals("2,5 % du volume", volumeProgressLabel(0.025f))
        assertEquals("42 % du volume", volumeProgressLabel(0.42f))
    }

    @Test
    fun frenchDateUsesFrenchMonthsAndFirst() {
        val utc = kotlinx.datetime.TimeZone.UTC
        assertEquals("1er décembre 2026", frenchDate(1_796_083_200_000L, utc))
        assertEquals("2 décembre 2026", frenchDate(1_796_169_600_000L, utc))
    }

    @Test
    fun navigationFilterIgnoresAccentsAndCase() {
        assertEquals("l'eglise de combray", foldForFilter("  L’Église   de Combray "))
    }
}

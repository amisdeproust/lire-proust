package fr.samp.proustreader.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FrenchHyphenatorTest {
    private fun shown(word: String): String {
        val points = FrenchHyphenator.breakPoints(word).toSet()
        return word.mapIndexed { index, char -> (if (index in points) "-" else "") + char }.joinToString("")
    }

    @Test
    fun coupeLesMotsFrancaisSelonLesMotifs() {
        assertEquals("long-temps", shown("longtemps"))
        assertEquals("par-ti-cu-lier", shown("particulier"))
        assertEquals("in-com-pré-hen-sible", shown("incompréhensible"))
        assertEquals("mé-temp-sy-cose", shown("métempsycose"))
    }

    @Test
    fun laisseIntactsMotsCourtsEtNomsPropres() {
        val text = "Le Guermantes de Combray avait une église."
        val result = FrenchHyphenator.hyphenate(text)
        assertTrue(result.display.substringBefore(" avait").none { it == SOFT_HYPHEN })
        assertEquals(text, result.display.replace(SOFT_HYPHEN.toString(), ""))
    }

    @Test
    fun correspondanceDesDecalagesDansLesDeuxSens() {
        val text = "Longtemps, je me suis couché de bonne heure ; l’incompréhensible métempsycose."
        val result = FrenchHyphenator.hyphenate(text)
        assertTrue(result.insertions.isNotEmpty())
        for (logical in 0..text.length) {
            val display = result.displayOffset(logical)
            assertEquals(logical, result.logicalOffset(display), "aller-retour pour $logical")
            if (logical < text.length) assertEquals(text[logical], result.display[display])
        }
        // Un tiret affiché renvoie au caractère logique qui le suit.
        result.display.forEachIndexed { index, char ->
            if (char == SOFT_HYPHEN) {
                val logical = result.logicalOffset(index)
                assertEquals(result.displayOffset(logical), index + 1)
            }
        }
    }
}

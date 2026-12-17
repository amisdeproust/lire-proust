package fr.samp.proustreader.data

/** Tiret conditionnel (U+00AD) : point de coupure invisible tant que la ligne n'y est pas coupée. */
const val SOFT_HYPHEN: Char = '­'

/**
 * Texte d'affichage où des tirets conditionnels ont été insérés, avec la correspondance entre
 * les décalages du texte d'origine (« logiques », ceux des ancrages, signets et recherches)
 * et ceux du texte affiché.
 *
 * [insertions] : positions logiques, croissantes, devant lesquelles un tiret a été inséré.
 */
class SoftHyphenatedText(val original: String, val display: String, val insertions: IntArray) {
    /** Position affichée du caractère logique [logical] (ou de la fin du texte). */
    fun displayOffset(logical: Int): Int {
        val clamped = logical.coerceIn(0, original.length)
        return clamped + countInsertionsAtOrBefore(clamped)
    }

    /** Caractère logique affiché en [display] ; un tiret inséré renvoie au caractère qui le suit. */
    fun logicalOffset(display: Int): Int {
        val clamped = display.coerceIn(0, this.display.length)
        // Nombre de tirets dont la position affichée (insertions[i] + i) précède [clamped].
        var low = 0
        var high = insertions.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (insertions[mid] + mid < clamped) low = mid + 1 else high = mid
        }
        return (clamped - low).coerceIn(0, original.length)
    }

    private fun countInsertionsAtOrBefore(logical: Int): Int {
        var low = 0
        var high = insertions.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (insertions[mid] <= logical) low = mid + 1 else high = mid
        }
        return low
    }

    companion object {
        fun unchanged(text: String) = SoftHyphenatedText(text, text, IntArray(0))
    }
}

/**
 * Césure française par motifs de Liang (motifs hyph-fr de TeX, licence MIT).
 * Sert là où le moteur de texte ne césure pas lui-même (iOS) : on insère des tirets
 * conditionnels, que le moteur utilise comme points de coupure.
 *
 * Règles typographiques : au moins [MIN_LEFT] lettres avant la coupure et [MIN_RIGHT] après ;
 * mots d'au moins [MIN_WORD] lettres ; noms propres (initiale majuscule) jamais coupés.
 */
object FrenchHyphenator {
    const val MIN_LEFT = 2
    const val MIN_RIGHT = 3
    const val MIN_WORD = 6

    private val patterns: Map<String, IntArray> by lazy { parsePatterns(FRENCH_HYPHENATION_PATTERNS) }
    private val maxPatternLength: Int by lazy { patterns.keys.maxOf { it.length } }

    fun hyphenate(text: String): SoftHyphenatedText {
        val insertions = ArrayList<Int>()
        var index = 0
        while (index < text.length) {
            if (!text[index].isLetter()) {
                index++
                continue
            }
            var end = index
            while (end < text.length && text[end].isLetter()) end++
            val word = text.substring(index, end)
            if (word.length >= MIN_WORD && !word[0].isUpperCase()) {
                breakPoints(word).forEach { insertions += index + it }
            }
            index = end
        }
        if (insertions.isEmpty()) return SoftHyphenatedText.unchanged(text)
        val display = StringBuilder(text.length + insertions.size)
        var previous = 0
        insertions.forEach { position ->
            display.append(text, previous, position).append(SOFT_HYPHEN)
            previous = position
        }
        display.append(text, previous, text.length)
        return SoftHyphenatedText(text, display.toString(), insertions.toIntArray())
    }

    /** Positions (dans le mot) devant lesquelles une coupure est permise. */
    fun breakPoints(word: String): List<Int> {
        val lower = word.lowercase()
        if (lower.length != word.length) return emptyList()
        val dotted = ".$lower."
        val levels = IntArray(dotted.length + 1)
        for (start in dotted.indices) {
            val limit = minOf(dotted.length, start + maxPatternLength)
            for (end in start + 1..limit) {
                val values = patterns[dotted.substring(start, end)] ?: continue
                for (k in values.indices) {
                    if (values[k] > levels[start + k]) levels[start + k] = values[k]
                }
            }
        }
        // levels[i] : valeur entre dotted[i-1] et dotted[i] ; dans le mot, la coupure devant
        // la lettre j correspond à i = j + 1.
        return (MIN_LEFT..word.length - MIN_RIGHT).filter { j -> levels[j + 1] % 2 == 1 }
    }

    private fun parsePatterns(source: String): Map<String, IntArray> {
        val result = HashMap<String, IntArray>()
        source.split(' ').filter { it.isNotEmpty() }.forEach { pattern ->
            val letters = StringBuilder()
            val values = ArrayList<Int>()
            var pending = 0
            pattern.forEach { char ->
                if (char.isDigit()) {
                    pending = char.digitToInt()
                } else {
                    values += pending
                    pending = 0
                    letters.append(char)
                }
            }
            values += pending
            result[letters.toString()] = values.toIntArray()
        }
        return result
    }
}

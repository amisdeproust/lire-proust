package fr.samp.proustreader.data

/**
 * Construction sûre des requêtes de recherche et repérage de l'occurrence dans le texte.
 *
 * L'index FTS4 du corpus utilise le découpage `unicode61`, qui ignore la casse et les accents et
 * coupe les mots aux apostrophes et aux traits d'union. La saisie du lecteur n'est jamais passée
 * telle quelle à `MATCH` : chaque mot devient une expression entre guillemets, formée uniquement
 * de lettres et de chiffres, si bien que la ponctuation, les guillemets et les mots `OR`, `AND`,
 * `NOT` ou `NEAR` ne peuvent pas produire une requête invalide ou changer de sens.
 */
object SearchQuery {
    /**
     * Requête FTS4, ou null si la saisie ne contient aucun mot.
     * - recherche par mots : chaque mot saisi est une expression préfixe (`"l eglise*"` pour
     *   « l'église »), et tous les mots doivent figurer dans le passage ;
     * - expression exacte : tous les mots forment une seule expression, sans préfixe.
     */
    fun ftsQuery(rawQuery: String, exactPhrase: Boolean): String? {
        val words = rawQuery.trim().split(WHITESPACE)
            .map(::ftsTokens)
            .filter { it.isNotEmpty() }
        if (words.isEmpty()) return null
        return if (exactPhrase) {
            "\"" + words.flatten().joinToString(" ") + "\""
        } else {
            words.joinToString(" ") { tokens -> "\"" + tokens.joinToString(" ") + "*\"" }
        }
    }

    /**
     * Début de la première occurrence de la recherche dans le texte (0 si aucune), sans tenir
     * compte de la casse, des accents, de la forme de l'apostrophe ni des espaces insécables :
     * le lecteur s'ouvre exactement sur le mot trouvé. Une occurrence en début de mot est
     * préférée à une occurrence à l'intérieur d'un mot.
     */
    fun matchOffset(text: String, rawQuery: String, exactPhrase: Boolean): Int =
        matchRange(text, rawQuery, exactPhrase)?.first ?: 0

    /**
     * Étendue de la première occurrence (début inclus, fin exclue), ou null si aucune. En recherche
     * par mots, l'étendue va jusqu'à la fin du mot trouvé (« madel » surligne « madeleine ») ; en
     * expression exacte, elle couvre l'expression.
     */
    fun matchRange(text: String, rawQuery: String, exactPhrase: Boolean): IntRange? {
        val foldedText = fold(text)
        val candidates = if (exactPhrase) {
            listOf(fold(rawQuery.trim().replace(WHITESPACE, " ")))
        } else {
            rawQuery.trim().split(WHITESPACE).map(::fold).filter { it.length >= 2 }
        }
        val (start, needle) = candidates
            .mapNotNull { needle -> firstWordStartMatch(foldedText, needle)?.let { it to needle } }
            .minByOrNull { it.first }
            ?: return null
        var end = start + needle.length
        if (!exactPhrase) {
            while (end < text.length && text[end].isLetterOrDigit()) end += 1
        }
        return start until end.coerceAtMost(text.length)
    }

    /**
     * Toutes les occurrences à surligner dans [text] (début inclus, fin exclue), triées, avec le
     * même repli que [matchRange] (casse, accents, apostrophes) : « eglise » surligne « église ».
     * En expression exacte, seule l'expression entière est surlignée, jamais ses mots isolés ;
     * en recherche par mots, chaque mot (deux caractères au moins) l'est jusqu'à la fin du mot
     * trouvé, de préférence en début de mot.
     */
    fun highlightRanges(text: String, rawQuery: String, exactPhrase: Boolean): List<IntRange> {
        val foldedText = fold(text)
        val needles = if (exactPhrase) {
            listOf(fold(rawQuery.trim().replace(WHITESPACE, " "))).filter { it.isNotEmpty() }
        } else {
            rawQuery.trim().split(WHITESPACE).map(::fold).filter { it.length >= 2 }.distinct()
        }
        val ranges = mutableListOf<IntRange>()
        needles.forEach { needle ->
            var index = foldedText.indexOf(needle)
            while (index >= 0) {
                val atWordStart = index == 0 || !foldedText[index - 1].isLetterOrDigit()
                if (atWordStart) {
                    var end = index + needle.length
                    if (!exactPhrase) {
                        while (end < text.length && text[end].isLetterOrDigit()) end += 1
                    } else if (end < text.length && text[end].isLetterOrDigit()) {
                        // « je me » ne surligne pas « je mets ».
                        index = foldedText.indexOf(needle, index + 1)
                        continue
                    }
                    ranges += index until end
                }
                index = foldedText.indexOf(needle, index + 1)
            }
        }
        return ranges.sortedBy { it.first }
    }

    /**
     * Repli caractère par caractère (la longueur est conservée, donc les positions aussi) :
     * minuscules, accents retirés, apostrophes et traits d'union unifiés, espaces insécables
     * ramenées à l'espace.
     */
    fun fold(value: String): String {
        val builder = StringBuilder(value.length)
        value.forEach { character -> builder.append(foldChar(character)) }
        return builder.toString()
    }

    private fun foldChar(character: Char): Char = when (character) {
        '\'', '’', 'ʼ', '‘', '′' -> '\''
        '-', '‐', '‑', '–', '—' -> '-'
        ' ', ' ', ' ', '\t', '\n', '\r' -> ' '
        else -> {
            if (character.isSurrogate()) {
                character
            } else {
                val base = canonicalDecomposition(character.toString())
                    .firstOrNull { it.category != CharCategory.NON_SPACING_MARK }
                    ?: character
                base.lowercaseChar()
            }
        }
    }

    private fun firstWordStartMatch(foldedText: String, needle: String): Int? {
        if (needle.isEmpty()) return null
        var first: Int? = null
        var index = foldedText.indexOf(needle)
        while (index >= 0) {
            if (first == null) first = index
            if (index == 0 || !foldedText[index - 1].isLetterOrDigit()) return index
            index = foldedText.indexOf(needle, index + 1)
        }
        return first
    }

    /** Mots au sens du découpage `unicode61` : suites de lettres et de chiffres, accents retirés. */
    private fun ftsTokens(word: String): List<String> =
        fold(word).split(NON_WORD).filter { it.isNotEmpty() }

    private val WHITESPACE = Regex("\\s+")
    private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
}

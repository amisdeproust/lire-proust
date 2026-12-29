package fr.samp.proustreader.data

/**
 * Réglages typographiques, ambiance et dernière position, rangés dans le stockage clé-valeur du
 * système (fichier `reader_preferences` sur Android). Les valeurs lues sont bornées : un réglage
 * hors limites (ancienne version, valeur corrompue) ne peut pas rendre le texte illisible.
 */
class KeyValueReaderSettings(private val store: KeyValueStore) : ReaderSettingsStore {
    override fun read(): ReaderPreferencesSnapshot = ReaderPreferencesSnapshot(
        volumeId = store.getString(KEY_VOLUME_ID),
        ordinal = store.getInt(KEY_ORDINAL, 0).coerceAtLeast(0),
        characterOffset = store.getInt(KEY_CHARACTER_OFFSET, 0).coerceAtLeast(0),
        readingMode = ReadingMode.entries.firstOrNull { it.name == store.getString(KEY_READING_MODE) }
            ?: ReadingMode.Paginated,
        typography = TypographySettings(
            fontSizeSp = store.getFloat(KEY_FONT_SIZE, 20f).coerceIn(16f, 32f),
            lineHeightMultiplier = store.getFloat(KEY_LINE_HEIGHT, 1.52f).coerceIn(1.25f, 2f),
            horizontalMarginDp = store.getFloat(KEY_MARGIN, 24f).coerceIn(12f, 56f),
            paragraphSpacingDp = store.getFloat(KEY_PARAGRAPH_SPACING, 18f).coerceIn(0f, 36f),
            firstLineIndentEm = store.getFloat(KEY_FIRST_LINE_INDENT, 0f).coerceIn(0f, 2f),
            justified = store.getBoolean(KEY_JUSTIFIED, true),
            hyphenation = store.getBoolean(KEY_HYPHENATION, true),
        ),
        ambiance = ReaderAmbiance.entries.firstOrNull { it.name == store.getString(KEY_AMBIANCE) }
            ?: ReaderAmbiance.Ivory,
    )

    override fun needsLayoutMigration(): Boolean = store.getInt(KEY_CORPUS_LAYOUT, 0) < CORPUS_LAYOUT

    override fun migrateLayout(convert: OrdinalConversion) {
        val fromLayout = store.getInt(KEY_CORPUS_LAYOUT, 0)
        if (fromLayout >= CORPUS_LAYOUT) return
        val ordinal = store.getInt(KEY_ORDINAL, 0).coerceAtLeast(0)
        // Le tout début d'un volume reste le début, même si une dédicace y a été rétablie.
        val converted = store.getString(KEY_VOLUME_ID)?.takeIf { ordinal > 0 }?.let { convert(it, ordinal, fromLayout) }
        store.edit {
            if (converted != null) putInt(KEY_ORDINAL, converted)
            putInt(KEY_CORPUS_LAYOUT, CORPUS_LAYOUT)
        }
    }

    override fun saveAmbiance(ambiance: ReaderAmbiance) {
        store.edit { putString(KEY_AMBIANCE, ambiance.name) }
    }

    override fun savePosition(volumeId: String, ordinal: Int, characterOffset: Int, readingMode: ReadingMode) {
        store.edit {
            putString(KEY_VOLUME_ID, volumeId)
            putInt(KEY_ORDINAL, ordinal.coerceAtLeast(0))
            putInt(KEY_CHARACTER_OFFSET, characterOffset.coerceAtLeast(0))
            putString(KEY_READING_MODE, readingMode.name)
        }
    }

    override fun saveTypography(settings: TypographySettings) {
        store.edit {
            putFloat(KEY_FONT_SIZE, settings.fontSizeSp)
            putFloat(KEY_LINE_HEIGHT, settings.lineHeightMultiplier)
            putFloat(KEY_MARGIN, settings.horizontalMarginDp)
            putFloat(KEY_PARAGRAPH_SPACING, settings.paragraphSpacingDp)
            putFloat(KEY_FIRST_LINE_INDENT, settings.firstLineIndentEm)
            putBoolean(KEY_JUSTIFIED, settings.justified)
            putBoolean(KEY_HYPHENATION, settings.hyphenation)
        }
    }

    companion object {
        const val STORE_NAME = "reader_preferences"
        const val KEY_CORPUS_LAYOUT = "corpus_layout"
        private const val KEY_VOLUME_ID = "volume_id"
        private const val KEY_ORDINAL = "ordinal"
        private const val KEY_CHARACTER_OFFSET = "character_offset"
        private const val KEY_READING_MODE = "reading_mode"
        private const val KEY_FONT_SIZE = "font_size"
        private const val KEY_LINE_HEIGHT = "line_height"
        private const val KEY_MARGIN = "margin"
        private const val KEY_PARAGRAPH_SPACING = "paragraph_spacing"
        private const val KEY_FIRST_LINE_INDENT = "first_line_indent"
        private const val KEY_JUSTIFIED = "justified"
        private const val KEY_HYPHENATION = "hyphenation"
        private const val KEY_AMBIANCE = "ambiance"
    }
}

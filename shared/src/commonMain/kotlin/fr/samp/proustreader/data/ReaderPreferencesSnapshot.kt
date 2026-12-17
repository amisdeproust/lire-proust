package fr.samp.proustreader.data

data class ReaderPreferencesSnapshot(
    val volumeId: String?,
    val ordinal: Int,
    val characterOffset: Int,
    val readingMode: ReadingMode,
    val typography: TypographySettings,
    val ambiance: ReaderAmbiance = ReaderAmbiance.Ivory,
)


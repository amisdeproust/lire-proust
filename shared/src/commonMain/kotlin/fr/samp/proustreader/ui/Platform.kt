package fr.samp.proustreader.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import fr.samp.proustreader.data.BookmarkRepository
import fr.samp.proustreader.data.CorpusAccess
import fr.samp.proustreader.data.NewsSource
import fr.samp.proustreader.data.ReaderSettingsStore

/**
 * Ce que chaque système fournit à l'interface partagée (ADR 0009) : accès au corpus, réglages,
 * signets, actualités, version affichée, journal et couleur des barres système.
 */
class LireProustPlatform(
    val corpus: CorpusAccess,
    val settings: ReaderSettingsStore,
    val bookmarks: BookmarkRepository,
    val news: NewsSource,
    val versionName: String,
    /** Journal technique du système (Logcat sur Android). */
    val log: (level: LogLevel, tag: String, message: String, error: Throwable?) -> Unit = { _, _, _, _ -> },
    /** Barres système accordées à l'ambiance : icônes claires si [dark], fond [paperArgb]. */
    val onSystemBarsChanged: (dark: Boolean, paperArgb: Int) -> Unit = { _, _ -> },
)

enum class LogLevel { Warning, Error }

val LocalLireProustPlatform = staticCompositionLocalOf<LireProustPlatform> {
    error("LireProustPlatform n'est pas fourni : appeler ProustReaderApp depuis le point d'entrée du système.")
}

internal fun LireProustPlatform.warn(tag: String, message: String, error: Throwable? = null) =
    log(LogLevel.Warning, tag, message, error)

internal fun LireProustPlatform.error(tag: String, message: String, error: Throwable? = null) =
    log(LogLevel.Error, tag, message, error)

/** Nom et crédits affichés dans l'écran « À propos » (l'application n'existe qu'en français). */
const val APP_NAME = "Lire Proust"
const val DEVELOPER_NAME = "Eric Unger"

/** Expose les `testTag` aux outils de test du système (uiautomator sur Android). */
expect fun Modifier.exposeTestTagsToSystem(): Modifier

/** Retour arrière du système (bouton ou geste Retour d'Android ; rien sur iOS). */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

/**
 * Vrai si le moteur de texte de la plateforme applique `Hyphens.Auto` (Android).
 * Sinon (iOS), l'app insère elle-même des tirets conditionnels (FrenchHyphenator).
 */
expect val TEXT_ENGINE_HYPHENATES: Boolean

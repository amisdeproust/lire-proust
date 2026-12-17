package fr.samp.proustreader.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

actual fun Modifier.exposeTestTagsToSystem(): Modifier = this

/** iOS n'a pas de bouton Retour : chaque écran garde son bouton de fermeture visible. */
@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

/** Le moteur Skia de Compose ignore `Hyphens.Auto` sur iOS (sonde HyphenationProbeTest, 16/12/2026). */
actual val TEXT_ENGINE_HYPHENATES: Boolean = false

package fr.samp.proustreader

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.test.services.storage.TestStorage

/**
 * Capture d'écran déposée dans le stockage de test (captures/<nom>.png), pour le contrôle
 * visuel. Elle documente le test sans en faire partie : l'émulateur de l'intégration continue
 * ne rend pas toujours l'image à temps (« Failed waiting for PixelCopy! », exécution
 * 46940653908). On réessaie trois fois, puis on signale l'absence de capture sans faire
 * échouer le test, dont les vérifications portent sur l'arbre sémantique.
 */
internal fun ComposeTestRule.saveCapture(name: String) {
    repeat(CAPTURE_ATTEMPTS) { attempt ->
        waitForIdle()
        val bitmap = runCatching { onRoot().captureToImage().asAndroidBitmap() }
            .onFailure { Log.w(CAPTURE_TAG, "Capture « $name », essai ${attempt + 1} : ${it.message}") }
            .getOrNull()
        if (bitmap != null) {
            TestStorage().openOutputFile("captures/$name.png").use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            return
        }
        Thread.sleep(500)
    }
    Log.w(CAPTURE_TAG, "Capture « $name » abandonnée après $CAPTURE_ATTEMPTS essais.")
}

private const val CAPTURE_ATTEMPTS = 3
private const val CAPTURE_TAG = "ProustReaderTests"

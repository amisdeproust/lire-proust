package fr.samp.proustreader.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

/**
 * Literata (licence OFL), lue dans le paquet de l'application iOS, où elle est copiée depuis
 * `shared/src/androidMain/res/font`. À défaut (paquet incomplet), la fonte serif du système.
 */
actual val LiterataFontFamily: FontFamily by lazy {
    val regular = bundledFont("literata_variable")
    val italic = bundledFont("literata_italic_variable")
    if (regular == null || italic == null) {
        FontFamily.Serif
    } else {
        FontFamily(
            Font("Literata", regular, FontWeight.Normal, FontStyle.Normal),
            Font("Literata-Italic", italic, FontWeight.Normal, FontStyle.Italic),
        )
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun bundledFont(name: String): ByteArray? {
    val path = NSBundle.mainBundle.pathForResource(name, "ttf") ?: return null
    val data = NSData.dataWithContentsOfFile(path) ?: return null
    val bytes = ByteArray(data.length.toInt())
    if (bytes.isNotEmpty()) {
        bytes.usePinned { pinned -> memcpy(pinned.addressOf(0), data.bytes, data.length) }
    }
    return bytes
}

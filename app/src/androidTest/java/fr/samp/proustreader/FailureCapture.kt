package fr.samp.proustreader

import android.graphics.Bitmap
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.services.storage.TestStorage
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * En cas d'échec, dépose une capture de l'écran entier (fenêtres système comprises) et l'arbre
 * d'accessibilité de Compose dans `captures/echec-<classe>-<test>.*`, rapatriés par Gradle :
 * un échec sur l'émulateur de l'intégration continue peut ainsi être compris sans le reproduire.
 * À déclarer avec un ordre supérieur à celui de la règle Compose, pour s'exécuter avant elle.
 */
class FailureCapture(private val semanticsTree: () -> String) : TestWatcher() {
    override fun failed(e: Throwable?, description: Description) {
        val name = "echec-${description.testClass?.simpleName}-${description.methodName}"
        runCatching {
            val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            if (bitmap != null) {
                TestStorage().openOutputFile("captures/$name.png").use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
            }
        }.onFailure { Log.w(TAG, "Capture d'échec impossible", it) }
        runCatching {
            val tree = semanticsTree()
            Log.e(TAG, "$name\n$tree")
            TestStorage().openOutputFile("captures/$name.txt").use { it.write(tree.toByteArray()) }
        }.onFailure { Log.w(TAG, "Arbre sémantique indisponible", it) }
    }

    private companion object {
        const val TAG = "FailureCapture"
    }
}

/** Représentation textuelle d'un nœud sémantique et de ses descendants, pour le diagnostic. */
fun androidx.compose.ui.semantics.SemanticsNode.printTree(indent: String = ""): String = buildString {
    append(indent)
    append(boundsInRoot)
    config.forEach { (key, value) -> append(" ").append(key.name).append("=").append(value) }
    children.forEach { child -> append("\n").append(child.printTree("$indent  ")) }
}

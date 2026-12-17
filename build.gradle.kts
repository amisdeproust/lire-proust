plugins {
    id("com.android.application") version "9.2.0" apply false
    // Module partagé Android/iOS (ADR 0004, ADR 0009) : bibliothèque Android de Kotlin Multiplatform.
    id("com.android.kotlin.multiplatform.library") version "9.2.0" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.3.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
}

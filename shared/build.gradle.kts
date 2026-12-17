// Code partagé entre Android et iOS (ADR 0004, ADR 0009) : modèle de lecture, recherche et
// interface Compose. Chaque système fournit l'accès au corpus, aux réglages, aux signets et aux
// actualités (LireProustPlatform).
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Compose Multiplatform 1.12.x : dernière version compatible avec Kotlin 2.3 (la 1.13 exige
// Kotlin 2.4). Elle repose sur Jetpack Compose 1.12.1.
val composeMultiplatform = "1.12.2"
// Material 3 : dernière version stable de Compose Multiplatform (Jetpack Material 3 1.4.0) ;
// les versions 1.12 ne sont qu'en alpha.
val composeMaterial3 = "1.9.0"

kotlin {
    android {
        namespace = "fr.samp.proustreader.shared"
        compileSdk = 37
        minSdk = 26
        withHostTestBuilder {}
        androidResources {
            enable = true
        }
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "LireProustShared"
            isStatic = true
            // SQLite du système iOS, utilisé par NativeSQLiteDriver.
            linkerOpts("-lsqlite3")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.compose.runtime:runtime:$composeMultiplatform")
            implementation("org.jetbrains.compose.foundation:foundation:$composeMultiplatform")
            implementation("org.jetbrains.compose.ui:ui:$composeMultiplatform")
            implementation("org.jetbrains.compose.material3:material3:$composeMaterial3")
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
        }
        iosMain.dependencies {
            // SQLite du système iOS pour la base du corpus (androidx.sqlite, multiplateforme).
            implementation("androidx.sqlite:sqlite:2.7.1")
            implementation("androidx.sqlite:sqlite-framework:2.7.1")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.13.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// Affiche la sortie des tests iOS (sondes de rendu) dans le journal de CI.
tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest>().configureEach {
    testLogging { showStandardStreams = true }
}

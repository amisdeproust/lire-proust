plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "fr.samp.proustreader"
    compileSdk = 37

    defaultConfig {
        applicationId = "fr.lireproust.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        // Lanceur des tests instrumentés : il coupe l'accès réseau des actualités (aucun test ne
        // dépend du site), sauf pour les tests qui fournissent leur propre faux fichier.
        testInstrumentationRunner = "fr.samp.proustreader.LireProustTestRunner"
        // Les tests instrumentés déposent leurs captures dans le stockage de test, que Gradle
        // rapatrie dans app/build/outputs/connected_android_test_additional_output.
        testInstrumentationRunnerArguments["useTestStorageService"] = "true"

        // Fichier des actualités de la SAMP (ADR 0008). Une autre adresse, celle de la recette du
        // site par exemple, peut être essayée avec -PnewsFeedUrl=https://… ; jamais en clair.
        val newsFeedUrl = (project.findProperty("newsFeedUrl") as String?)
            ?: "https://www.amisdeproust.fr/api/lire-proust/actualites.json"
        require(newsFeedUrl.startsWith("https://")) { "newsFeedUrl doit commencer par https://" }
        buildConfigField("String", "NEWS_FEED_URL", "\"$newsFeedUrl\"")
    }

    // Clé d'envoi Google Play (Play App Signing) : jamais dans le dépôt. Le fichier et les mots de
    // passe viennent de variables d'environnement (poste local ou secrets de l'intégration
    // continue). Sans elles, la version de publication est construite sans signature.
    val uploadStoreFile = System.getenv("LIRE_PROUST_UPLOAD_STORE_FILE")
    val uploadSigning = uploadStoreFile?.let { path ->
        signingConfigs.create("upload") {
            storeFile = file(path)
            storePassword = System.getenv("LIRE_PROUST_UPLOAD_STORE_PASSWORD")
            keyAlias = System.getenv("LIRE_PROUST_UPLOAD_KEY_ALIAS") ?: "upload"
            keyPassword = System.getenv("LIRE_PROUST_UPLOAD_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = uploadSigning
            // R8 retire le code et les ressources inutilisés. La version ainsi réduite est
            // installée et parcourue sur l'émulateur à chaque exécution de l'intégration continue
            // (tools/ci/essai-version-publiee.sh).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(project(":shared"))
    val composeBom = platform("androidx.compose:compose-bom:2026.08.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    // Implémentation réelle d'org.json pour les tests sur la JVM (android.jar n'en contient que des bouchons).
    testImplementation("org.json:json:20250517")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.services:storage:1.6.0")
    androidTestUtil("androidx.test.services:test-services:1.6.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

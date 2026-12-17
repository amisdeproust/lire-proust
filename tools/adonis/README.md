# Outils pour ADONIS

## `Preparer-Emulateurs.ps1`

Prépare le poste Windows ADONIS pour la compilation de référence et les essais sur émulateurs.

À lancer **par le propriétaire**, dans une fenêtre PowerShell :

```powershell
powershell -ExecutionPolicy Bypass -File "D:\@REFERENCES\_Technique\ProustReader\outils\Preparer-Emulateurs.ps1"
```

Le script :

- relève l'environnement : machine, Git, Java, SDK, version de l'émulateur, accélération matérielle (`emulator -accel-check`) et espace libre ;
- clone le dépôt central **en lecture** dans `ProustReader\depot`, sur la branche indiquée par `-Branche` (par défaut `claude/mvp-base-aout`, la branche de travail en cours ; `-Branche main` pour la version publiée). Un clone déjà présent et sans modification est placé sur cette branche et mis à jour en avance rapide seulement ; s'il contient des modifications, il est laissé tel quel ;
- exécute deux fois `gradlew.bat testDebugUnitTest assembleDebug` et consigne la durée, les avertissements, les tests et la taille de l'APK ;
- installe les images système Android 16 (API 36, environ 1,8 Gio) et Android 8 (API 26, environ 0,9 Gio). Avec `-Avec16Ko`, il ajoute l'image Android 16 à pages de 16 Ko (environ 1,7 Gio). **Aucune licence n'est acceptée automatiquement** : si `sdkmanager` en présente une, c'est vous qui répondez ;
- crée cinq appareils virtuels sans jamais écraser un AVD existant :

| AVD | Écran | Densité | Android | Rôle |
|---|---|---|---|---|
| `PR_S23U_FHD_API36` | 1080 × 2316 | 450 dpi | 16 | grand téléphone en définition par défaut (*hypothèse S23 Ultra*) |
| `PR_S23U_QHD_API36` | 1440 × 3088 | 600 dpi | 16 | grand téléphone très dense (*hypothèse S23 Ultra*) |
| `PR_Moyen_API36` | 1080 × 2400 | 420 dpi | 16 | milieu de gamme |
| `PR_Petit_API26` | 720 × 1520 | 320 dpi | 8 | petit écran peu dense, version minimale |
| `PR_Tablette_API36` | 1600 × 2560 | 320 dpi | 16 | tablette 10 pouces |

- démarre `PR_S23U_FHD_API36`, installe l'APK, ouvre l'application, enregistre une capture et le journal des plantages ;
- lance ensuite les tests instrumentés (`gradlew connectedDebugAndroidTest`) sur cet émulateur et copie leurs résultats ainsi que les captures de contrôle du parcours (sommaire, filtre, section, crédits) dans `journaux\tests-<horodatage>\`. `-SansTestsInstrumentes` saute cette étape. L'émulateur reste ouvert.

Tous les résultats sont dans `ProustReader\journaux\`.

Les définitions et densités des profils « S23U » sont des hypothèses. Elles seront remplacées par les valeurs relevées sur l'appareil réel (`adb shell wm size`, `adb shell wm density`).

Un émulateur ne reproduit ni la dalle OLED, ni le rendu sous-pixel, ni la luminosité du S23 Ultra : le jugement typographique final reste à faire sur l'appareil physique.

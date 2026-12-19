# ADR 0009 — Plan de réalisation de la version iPhone et iPad

Date : 14 décembre 2026. Statut : **en cours** (demande du propriétaire du 14 décembre 2026 :
« lancer le développement de l'app pour iPhone/iPad »). Complète l'ADR 0004, qui reste la
décision de principe.

## Cadre

- Une seule application universelle iPhone et iPad, même nom (« Lire Proust ») et même
  identifiant (`fr.lireproust.app`) que sur Android, mêmes fonctions et mêmes actualités (ADR 0008).
- Code partagé par Kotlin Multiplatform et Compose Multiplatform. L'application Android reste la
  référence : chaque étape doit laisser l'intégration continue Android verte.
- Compilation, tests et captures sur les Mac hébergés par GitHub (`.github/workflows/ios.yml`),
  seulement pour les branches `claude/ios…` et à la demande, à cause du coût du macOS.
- Depuis le 28 avril 2026, App Store Connect exige Xcode 26 et le SDK iOS 26.

## Versions retenues

- Compose Multiplatform **1.12.2** (Jetpack Compose 1.12.1), dernière version compatible avec
  Kotlin 2.3.21, celui du projet. La 1.13 exige Kotlin 2.4 et `compileSdk` 37.1 : montée de
  version à faire séparément, après l'essai, si elle apporte quelque chose.
- Module partagé : plugin `com.android.kotlin.multiplatform.library` d'AGP 9 ; l'application
  Android reste dans `:app`, qui dépend de `:shared`.

## Étapes

1. **Module partagé et chaîne iOS.** `:shared` reçoit le modèle de lecture (`ReaderModels.kt`) et
   la recherche (`SearchQuery.kt`, décomposition Unicode fournie par chaque système). Les tests de
   la recherche s'exécutent sur la JVM Android et sur le simulateur iOS ; un cadre iOS contenant un
   écran Compose minimal est construit.
2. **Interface partagée.** Déplacement de l'interface Compose dans `:shared`, avec des interfaces
   pour ce qui dépend du système : base SQLite du corpus, préférences, signets, connexion des
   actualités, lecture JSON, ouverture de liens, retour arrière, fonte Literata (ressources
   Compose Multiplatform).
3. **Application iOS.** Projet Xcode minimal (`iosApp/`), base du corpus copiée dans le paquet,
   SQLite système, préférences dans `NSUserDefaults`, actualités par `NSURLSession`. Mise en page
   élargie sur iPad. Tests et captures automatiques sur simulateur iPhone et iPad.
4. **TestFlight**, après l'inscription de la SAMP au programme développeur Apple (exonération de
   la cotisation demandée à l'inscription, application gratuite).

## Avancement

- **Étape 1 (14/12/2026)** : faite. Android vert ; cadre iOS compilé avec Xcode 26.6.
- **Étape 2 (15/12/2026)** : faite. Tous les écrans, la pagination et le thème sont dans
  `shared/src/commonMain`. L'interface reçoit ce qui dépend du système par
  `LireProustPlatform` (`CorpusAccess`, `ReaderSettingsStore`, `BookmarkRepository`,
  `NewsSource`, version, journal, barres système) ; Android le fournit dans
  `app/…/ui/AndroidProustApp.kt` avec ses classes existantes. Exécution Android 49674915172 :
  compilation, tests unitaires, lint, 44/44 tests sur émulateur ; iOS 49674934177 : compilation.
  Différence visible : les réglages « Interligne » et « Retrait » s'affichent toujours avec une
  virgule décimale, quelle que soit la langue du téléphone.
- **Étape 3 (16/12/2026)** : l'app iOS se construit (XcodeGen, `iosApp/project.yml`), les
  tests partagés passent sur simulateur, et l'app s'ouvre sur iPhone 17 Pro et sur iPad avec le
  corpus et Literata (exécution 49690527531 ; captures sur la branche `captures-ios`, dossier
  `ios/`). Version Release pour appareil, non signée : 62 Mo. Écart constaté : sur iPhone, le
  texte justifié n'est pas césuré (`Hyphens.Auto` sans effet sur iOS), d'où de grands blancs
  entre les mots ; à traiter.
- **Césure sur iOS (16/12/2026)** : une sonde sur simulateur montre que `Hyphens.Auto` est sans
  effet sur iOS, mais que le moteur coupe aux tirets conditionnels (U+00AD) sans dessiner de
  trait d'union. L'app insère donc des tirets conditionnels (`FrenchHyphenator`, motifs hyph-fr
  sous licence MIT, cités dans les crédits) et les reconvertit en décalages du corpus ; les
  coupures sont visibles sur les captures (moins de grands blancs). Le remplacement des tirets
  de fin de ligne par « - » marche dans la sonde, mais pas encore dans l'app : enquête arrêtée
  le 16/12 à 3 h 20 UTC, GitHub refusant tout nouveau lancement (« spending limit » du compte).
  Les commits a74648d à 1f07438 n'ont pas eu de passage Android complet.
- **Trait d'union visible (19/12/2026)** : réglé. Skia coupe au tiret conditionnel comme s'il
  n'avait aucune largeur et ne dessine rien. Après mise en page, chaque tiret qui finit une ligne
  devient un « - » à chasse annulée (interlettrage -0,3 em), qui déborde dans la marge (trait
  d'union suspendu) ; le pager est élargi d'autant pour ne pas le rogner. Les décalages ne changent
  pas (même longueur de texte). Vérifié sur simulateur iPhone (exécution 50517789401).
- **Dépôt public (17/12/2026)** : le travail continue dans `amisdeproust/lire-proust` (public,
  sans l'historique du dépôt privé). Le flux « Relance iOS » relance l'essai iOS quand aucun Mac
  Apple Silicon n'est attribué, ou quand seule l'ouverture dans le simulateur a échoué (plafond :
  60 essais par commit).
- **File des Mac GitHub** : les Mac Apple Silicon (`macos-26`) ont été saturés les 14 et
  15/12 (« job not acquired »). En attendant, le flux iOS se lance à la demande avec
  `mac=macos-26-intel` (compilation seule : Compose Multiplatform 1.12 ne publie plus de
  bibliothèques pour le simulateur Intel, donc pas de tests sur simulateur).

## Questions ouvertes pour le propriétaire

- Inscription Apple Developer de la SAMP : demande envoyée le 16/12/2026 (organisation à but non
  lucratif, exonération des frais demandée) ; en attente de vérification par Apple. L'étape 4
  (TestFlight) attend cette validation.
- Plafond de dépenses GitHub Actions (macOS facturé à la minute) : expliqué, pas encore décidé ;
  depuis le 16/12/2026, les minutes gratuites du mois sont épuisées et plus aucun flux ne démarre.
- Version minimale : iOS 16 retenue par défaut le 15/12/2026 (le propriétaire a un iPhone et un
  iPad, versions inconnues).

# Jalon A — État de référence du prototype

- Date : 22 novembre 2026
- Commit examiné : `5bba4b7` — *Initialise le lecteur Android Proust* (`main`, aucune modification du code)
- Rédaction : agent principal (Claude)

Ce rapport consigne ce qui a été **vérifié** (commande exécutée, sortie relevée) et distingue explicitement ce qui reste **à confirmer sur appareil**.

## 1. Machine, clone et état Git

| Élément | Constat |
|---|---|
| Dépôt central | `D:\@REFERENCES\_Technique\_git\proust-reader.git` sur **ADONIS** (Windows x64), dépôt nu, 59 objets non empaquetés, 7,02 Mio |
| Branches / étiquettes | `main` uniquement, aucune étiquette |
| Accès de l'agent au dépôt central | **lecture seule** : l'écriture (push) n'est pas possible en l'état |
| Clone de travail | `/home/claude/ProustReader` dans l'espace de travail cloud de l'agent (Linux), cloné depuis une copie fidèle des objets du dépôt central ; `git fsck --full` sans erreur |
| `git status --short --branch` | `## main...origin/main`, copie propre |
| `git log -5 --oneline --decorate` | `5bba4b7 (HEAD -> main, origin/main, origin/HEAD) Initialise le lecteur Android Proust` |
| Branche de travail | `claude/finalisation-mvp`, créée à partir de `5bba4b7` |

**Pourquoi ne pas cloner et compiler sur ADONIS même.** L'agent dispose sur ADONIS d'une machine virtuelle Linux dont le disque est plein (`/dev/sdc 9.8G 9.4G 0 100%`, `git clone` en échec « No space left on device ») et qui ne fournit que Java 11 (OpenJDK 11.0.33). La commande Windows `gradlew.bat` ne peut y être exécutée. La compilation de référence a donc été faite dans l'espace cloud ; une vérification `gradlew.bat` sous Windows et l'installation sur appareil restent à faire sur ADONIS (voir § 8).

## 2. Compilation de référence

Commande : `./gradlew testDebugUnitTest assembleDebug` (équivalent Linux de `gradlew.bat testDebugUnitTest assembleDebug`), sur une copie intacte du commit `5bba4b7` ; seul ajout local non versionné : `local.properties` (`sdk.dir`).

| Élément | Valeur relevée |
|---|---|
| JVM exécutant Gradle | OpenJDK 21.0.13 (Ubuntu) ; bytecode ciblé : Java 17 (`compileOptions`) |
| Gradle | 9.4.1 (wrapper du dépôt) |
| AGP / plugin Compose | 9.2.0 / 2.3.21 (inchangés) |
| SDK Android installé | `platforms;android-37.0` (r02), `build-tools;37.0.0`, `platform-tools` 37.0.3, cmdline-tools 16111833 |
| Machine | 2 vCPU, 7 Gio de RAM |
| Résultat | **BUILD SUCCESSFUL** |
| Tests Kotlin | `PaginationTest` : 2 tests, 0 échec, 0 erreur |
| Tests Python du corpus | `tools/corpus/test_import_wikisource.py` : 2 tests OK (Python 3.13, lxml 6.1.3) |
| Avertissements du compilateur Kotlin | aucun (`--warning-mode all`, aucune ligne `w:`) |
| Autres messages | « Unable to strip … libandroidx.graphics.path.so » (pas de NDK installé, sans incidence) ; suggestion d'activer le *configuration cache* |
| APK debug | **18 579 163 octets** (17,72 Mio) ; taille de téléchargement estimée par `apkanalyzer` : 18 038 090 octets |
| Contenu principal de l'APK | `classes.dex` 18,65 Mo non compressé (build debug non minifié) ; `assets/databases/proust-corpus.db` 14,98 Mo (6,81 Mo compressé) |

Temps mesurés :

| Scénario | Durée |
|---|---|
| Première compilation à froid | **non mesurable proprement** : Maven Central a répondu `429 Too Many Requests` à trois reprises pendant le téléchargement des dépendances ; la commande d'origine a réussi à la quatrième tentative, sans aucune modification de configuration |
| Recompilation complète (`clean`, `--no-build-cache`, dépendances déjà en cache, démarrage du démon inclus) | 37 s (44 tâches exécutées) |
| Incrémentale après modification de `ProustApp.kt` | 8 s (7 tâches exécutées) |
| Sans changement | 2 s |

Écart à noter : la taille de l'APK a varié de 67 482 octets entre deux compilations successives du même commit (18 511 681 puis 18 579 163 octets). Les builds debug ne sont pas garantis reproductibles bit à bit ; la reproductibilité sera vérifiée sur build release au jalon H. La mesure antérieure « environ 17,96 Mo » sur ADONIS n'est pas directement comparable (unité et environnement non précisés).

Constat annexe : `gradlew` est versionné en mode `100644` (non exécutable). Sans incidence sous Windows ; empêche `./gradlew` sous Linux/macOS sans `chmod +x`.

## 3. Audit du corpus embarqué

Vérifié par requêtes SQLite en lecture seule sur `app/src/main/assets/databases/proust-corpus.db` (SQLite 3.53.1).

- 7 volumes, **4 708 passages**, **7 225 597 caractères**, fichier de 14 983 168 octets (3 658 pages de 4 096 octets) ; index FTS4 `unicode61` sans contenu (`content=""`).
- Révisions MediaWiki verrouillées par volume dans `volume.source_revision` ; métadonnées d'édition et de source dans `corpus_meta`. **La date d'acquisition n'est pas enregistrée** dans la base (exigée pour l'écran « Sources et licences »).
- Types de blocs : 4 685 paragraphes, **23 titres seulement** (15 de niveau 1, 8 de niveau 2). *À l'ombre des jeunes filles en fleurs* n'a **aucun titre** ; certains titres fusionnent deux lignes (« PREMIÈRE PARTIE COMBRAY »). Un sommaire par parties et chapitres ne peut pas être dérivé du corpus actuel sans reprise du pipeline.
- 513 passages portent des italiques (`spans_json`), que l'application **n'affiche pas**.
- Paragraphes très longs : 292 passages de plus de 5 000 caractères, 11 de plus de 20 000, maximum **33 201** caractères (*La Prisonnière*).
- Typographie conservée : espaces insécables dans 3 816 passages, espaces fines insécables dans 6, apostrophe typographique ’ dans 4 285 (aucune apostrophe droite), tiret cadratin dans 2 507, guillemets « » dans 1 877.
- Les identifiants stables (`wikisource-1946:swann:00001`) sont **dérivés de l'ordinal** : toute réacquisition qui ajoute ou retire un bloc décale tous les identifiants suivants, et donc les signets et positions enregistrés.

## 4. Architecture existante (résumé fidèle)

- **`MainActivity`** : active l'affichage bord à bord et monte `ProustApp` dans `ProustTheme`.
- **`ProustApp.kt`** (445 lignes) : toute l'interface et tout l'état. Volumes, volume courant, ordinal focal, passages, mode, typographie, dialogues : `remember { mutableStateOf(...) }`, sans ViewModel ni `rememberSaveable`. Les appels au dépôt sont lancés depuis la composition (`LaunchedEffect`, `rememberCoroutineScope`).
- **`CorpusRepository`** : copie l'asset SQLite dans `databases/` **seulement si le fichier n'existe pas encore** (`if (target.exists() && target.length() > 0L) return`), puis l'ouvre en lecture seule. Il expose `loadVolumes()`, `loadWindow(volumeId, centerOrdinal, radius = 32)` (64 ou 65 passages) et `search()`, qui ajoute `*` à chaque mot, retire seulement les `"` et limite à 50 résultats triés par volume puis ordinal.
- **Mode continu** : `LazyColumn` sur la fenêtre chargée ; titres stylés à part ; message final « Fenêtre de lecture locale — la navigation par chapitres sera ajoutée au prochain jalon ».
- **Mode paginé** : `paginateMeasuredText` concatène toute la fenêtre en une chaîne (`joinToString("\n\n")`), puis cherche par dichotomie la plus longue sous-chaîne qui tient dans la page, avec `TextMeasurer`. Le calcul se fait dans `remember` pendant la composition, sur le fil principal. Les pages sont des `String`, sans ancrage ; affichage en `HorizontalPager` avec un numéro « n / N » propre à la fenêtre.
- **Typographie** : `FontFamily.Serif` (fonte système), corps 20 sp, interligne 1,52, marges 24 dp, espacement des paragraphes 18 dp, réglables par curseurs non persistés. Le curseur de corps affiche « pt » alors que la valeur est en sp. Un seul thème clair « parchemin ».
- **Manifeste fusionné** (`apkanalyzer`) : **aucune permission `INTERNET`** ; seule une permission interne `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` ajoutée par AndroidX ; `allowBackup="true"` ; libellé « Le Temps retrouvé ». La dépendance `ui-text-google-fonts` est déclarée mais inutilisée.

## 5. Vérifications fonctionnelles hors appareil

### Accessibilité du texte par la lecture suivie

Rien ne permet de charger les passages qui suivent la fenêtre initiale : seul un résultat de recherche déplace la fenêtre. Part du texte réellement lisible depuis l'ouverture d'un volume (64 premiers passages) :

| Volume | Passages | Caractères | Lisibles sans recherche |
|---|---:|---:|---:|
| Du côté de chez Swann | 1 012 | 994 067 | 12,4 % |
| À l'ombre des jeunes filles en fleurs | 791 | 1 230 150 | 7,9 % |
| Le Côté de Guermantes | 1 605 | 1 356 416 | 6,0 % |
| Sodome et Gomorrhe | 416 | 1 239 059 | 11,0 % |
| La Prisonnière | 370 | 947 830 | 7,2 % |
| Albertine disparue | 263 | 628 844 | 29,6 % |
| Le Temps retrouvé | 251 | 829 231 | 25,0 % |
| **Ensemble** | 4 708 | 7 225 597 | **12,4 %** |

### Recherche

La requête construite exactement comme dans `CorpusRepository.search()` a été rejouée contre la base :

- **Correct** : la casse et les accents sont neutralisés (`Âme` et `ame` → 442 passages) ; les apostrophes courbe et droite sont équivalentes (`l’âme` et `l'âme` → 421) ; `Saint-Loup` et `aujourd'hui` fonctionnent.
- **Erreur SQLite** : `(Swann` et `Guermantes)` provoquent `malformed MATCH expression`. Dans l'application, cette exception survient dans une coroutine lancée sans gestion d'erreur depuis `rememberCoroutineScope` : **fermeture brutale probable de l'application**, à confirmer sur appareil.
- **Résultats silencieusement vides ou détournés** : `«`, `-`, `"`, `*` ou `^` donnent 0 résultat sans message ; `a-` en donne 3 688 ; `OR`, `AND`, `NOT` sont traités comme des préfixes ordinaires.
- Les résultats ouvrent une fenêtre commençant 32 passages avant l'occurrence : en mode paginé, la lecture reprend en page 1 de cette fenêtre, **pas à l'occurrence** ; il n'y a pas de surlignage.

### Analyse de code, à confirmer sur appareil

- Une rotation ou la mort du processus recrée l'activité ; l'état n'étant ni sauvegardé ni persisté, le lecteur devrait **revenir au début du premier volume**.
- Pagination : jusqu'à 207 101 caractères par fenêtre (*Le Temps retrouvé*) mesurés par dichotomie sur le fil principal, à chaque changement de réglage. **Hypothèse** de gel de l'interface, voire de message « l'application ne répond pas » : à mesurer.
- Après une mise à jour de l'application, une base déjà copiée n'est **jamais remplacée** (certain d'après le code) : un corpus corrigé ne serait pas installé.

## 6. Écarts par rapport aux critères du MVP, par priorité

**P0 — empêche la lecture de l'œuvre**

1. 87,6 % du texte inaccessible par la lecture suivie (§ 5).
2. Perte de la position à la rotation et au redémarrage ; aucune persistance.
3. Fermeture brutale probable sur une requête contenant des parenthèses ; erreurs de recherche non présentées.
4. Pagination synchrone et globale sur de très grandes chaînes (risque de gel, à mesurer).
5. Base embarquée jamais mise à jour après installation.

**P1 — critères d'acceptation du MVP non remplis**

6. Pas de `TextAnchor`, `LayoutSignature` ni `PageMap` ; position perdue lors des changements de mode ou de réglage.
7. Mode paginé : titres, italiques et frontières de paragraphes perdus.
8. Résultat de recherche non positionné sur l'occurrence, pas de surlignage, pas d'extrait centré, pas de retour aux résultats.
9. Sommaire impossible avec le corpus actuel (23 titres, aucun pour le volume 2).
10. Préférences, dernière position et signets absents.
11. Fonte système au lieu de Literata embarquée ; pas de thèmes sépia et sombre ; pas de profil recommandé restaurable.
12. Écran « Sources et licences » absent ; date d'acquisition non conservée.
13. Politique de sauvegarde (`allowBackup=true`) non arrêtée.
14. Architecture sans ViewModel ; données utilisateur non séparées du corpus.
15. Accessibilité (TalkBack, 200 %), tests instrumentés et mesures de performance absents.
16. Identifiants de passage dérivés de l'ordinal, donc fragiles en cas de réacquisition.

**P2 — finitions**

17. `gradlew` non exécutable dans le dépôt ; libellé « pt » pour des sp ; dépendance `ui-text-google-fonts` inutilisée ; titres fusionnés ; nom « Le Temps retrouvé » ambigu.

## 7. Plan de réalisation

Les jalons B à H du cadrage sont conservés dans cet ordre, avec les précisions suivantes.

- **B — Architecture et persistance.** `ReaderViewModel` et états explicites ; `PreferencesRepository` (DataStore) ; `ReaderRepository` dans une base SQLite utilisateur distincte du corpus ; modèle `TextAnchor` (identifiant stable, décalage, empreinte de contexte) introduit dès ce jalon puisque la position persistée en dépend ; version du corpus dans `corpus_meta` et remplacement atomique de la base embarquée lorsque cette version change ; protection immédiate de la recherche contre les exceptions.
- **Avant C — reprise du pipeline corpus**, tant qu'aucune donnée utilisateur n'existe : extraction des parties et chapitres (titres manquants, titres fusionnés), date d'acquisition, identifiants indépendants de l'ordinal, puis audit comparatif avec la base actuelle (aucune perte de texte).
- **C — Navigation complète.** Chargement par fenêtres glissantes dans les deux sens, sommaire, progression par volume et pour l'œuvre, signets, test garantissant que chaque passage est atteignable.
- **D — Pagination robuste.** `PaginationEngine` hors du fil principal, pages définies par des intervalles de `TextAnchor`, cache par `LayoutSignature` pour la page courante et ses voisines, découpe à l'intérieur des paragraphes longs, conservation des styles ; tests et mesures.
- **E** (recherche), **F** (typographie et thèmes), **G** (accessibilité, confidentialité, conformité) et **H** (release candidate) : conformes au cadrage.

## 8. Répartition du travail

L'agent principal conserve l'architecture, l'algorithme de pagination, le modèle d'ancrage, la reprise du pipeline corpus, la sécurité et la confidentialité, l'intégration, la revue de code et la validation finale.

| Rôle (cadrage) | Modèle retenu | Tâches confiées, chacune sur une branche ou un *worktree* dédié |
|---|---|---|
| Luna | Claude Haiku | tests mécaniques (ancrages, Unicode, FTS) ; inventaire des cas limites ; jeu de 100 à 200 requêtes de recherche avec résultats attendus ; contrôles de cohérence du corpus ; matrices de QA ; documentation |
| Terra | Claude Sonnet | inspections visuelles et comparaison de captures ; laboratoire typographique (Literata, fonte de repli, corps, interlignes, thèmes) ; contrastes ; examen des écrans d'accessibilité |

Aucune contribution n'est intégrée sans revue par l'agent principal, tests verts et preuve (sortie de commande, capture).

## 9. Décisions et validations demandées au propriétaire

1. **Vérification sur appareil (fin du jalon A)** : brancher le Galaxy S23 Ultra en débogage USB sur ADONIS et autoriser l'agent à piloter un terminal Windows, **ou** autoriser la création d'un émulateur sur ADONIS (téléchargement d'une image système d'environ 1 à 2 Go).
2. **Écriture dans le dépôt central** : l'agent n'y a actuellement qu'un accès en lecture. Il faut soit lui donner l'accès en écriture, soit le laisser pousser par le terminal Windows.
3. **Nom de l'application** (« Le Temps retrouvé » désigne aussi le volume 7), **icône** et **package définitif** (`fr.samp.proustreader` ?).
4. **Licence du code** de l'application (le corpus restant sous CC BY-SA 4.0).
5. **Sauvegarde Android** : proposition par défaut, refuser la sauvegarde dans le nuage et n'autoriser que le transfert direct d'appareil à appareil des préférences, positions et signets, à confirmer.
6. **Reprise du corpus avant le jalon C** : réacquisition aux révisions Wikisource actuelles, ou extraction des titres aux révisions déjà verrouillées.

## 10. Sources des constats

Commandes exécutées le 22 novembre 2026 : `git fsck`, `git clone`, `git status`, `git log` ; `./gradlew testDebugUnitTest assembleDebug` (journaux conservés dans l'espace de travail) ; `apkanalyzer apk summary | file-size | download-size`, `apkanalyzer manifest print | permissions` ; `unzip -lv` ; `python3 -m unittest tools/corpus/test_import_wikisource.py` ; requêtes SQLite en lecture seule sur la base embarquée ; `df -h` et `java -version` sur la machine virtuelle d'ADONIS. Lecture intégrale de README.md, de l'ADR 0001, de docs/corpus/WIKISOURCE.md, de Strategie_app_Proust_Android.docx et de tous les fichiers source.

Écart documentaire relevé : le document de stratégie (30 août 2026) recommandait un mode continu seul pour le MVP et Room ; l'ADR 0001 et le cadrage du projet, qui font autorité, imposent le mode paginé dès le MVP et admettent SQLite direct pour le corpus. Le travail suit l'ADR.

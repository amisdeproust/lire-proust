# Parité fonctionnelle avec lireproust.fr

- Date : 23 novembre 2026
- Exigence du propriétaire : l'application Android doit offrir **au minimum** les fonctions et facilités du lecteur web de la SAMP, et si possible mieux.
- Référence web : https://lireproust.fr, qui redirige vers https://www.amisdeproust.fr/ressources/oeuvres-de-proust/lire.
- Base applicative comparée : branche `archive/ganymede-2026-08-31` (commit `762e8e1`), compilée et testée le 23 novembre 2026 (13 tests unitaires sur 13).

## 1. Sources de l'inventaire

- Le [mode d'emploi officiel du lecteur](https://www.amisdeproust.fr/ressources/oeuvres-de-proust/mode-d-emploi), lu en entier.
- L'interface du lecteur, inspectée dans Chrome : barre d'outils, menus, liste des langues.
- Les fichiers de données chargés par le lecteur, lus en lecture seule : `/assets/proust/corpus/index.json`, `/assets/proust/corpus/tome-N.json`, `/assets/proust/corpus/tome-N.search.json`, `/ressources/oeuvres-de-proust/annotations/recherche-du-temps-perdu.json` et `/ressources/oeuvres-de-proust/reperes/recherche-du-temps-perdu`.
- Le code de l'application : recherche par mots-clés, puis lecture ciblée des fichiers concernés.

## 2. Constat structurant : deux corpus différents

| | lireproust.fr | Application (août) |
|---|---|---|
| Source Wikisource | export EPUB par tome, révision verrouillée (Swann : révision 13425542, qualité « validé ») | pages « Texte entier », autres révisions (Swann : 4836324) |
| Découpage | 541 **sections** numérotées (001…), 4 685 paragraphes à identifiants stables (`t1-s001`, `t1-p0001`) | 4 708 blocs (4 685 paragraphes et 23 titres), identifiants dérivés de l'ordinal |
| Licence déclarée de la transcription | CC BY-SA 3.0 (export Wikisource) | CC BY-SA 4.0 (écran de crédits) — **écart à vérifier** |
| Annotations | 968 liens de référence (611 personnes, 108 artistes, 93 livres, 71 œuvres scéniques, 63 œuvres d'art reproduites, 15 titres de presse, 5 lieux, 2 autres), CC BY-SA 4.0, ciblés par paragraphe et par chaîne exacte | aucune |
| Autres œuvres | 5 : Les Plaisirs et les Jours, La Bible d'Amiens, Sésame et les lys, Pastiches et Mélanges, Chroniques | aucune |

Les deux corpus comptent le même nombre de paragraphes (4 685). **Recommandation : faire du corpus du site la source unique de l'application.** Mêmes sections, mêmes identifiants et mêmes références : une citation copiée dans l'application et un lien du site désigneraient le même paragraphe, et les 968 annotations s'appliqueraient sans retraitement. Cela règle aussi la fragilité des identifiants relevée au jalon A.

## 3. Tableau de parité

Légende : ✅ présent · 🟡 partiel · ❌ absent · ➕ amélioration possible propre à Android.

### Lecture et navigation

| Fonction du site | Application | Cible Android |
|---|---|---|
| Page d'accueil « Commencer » / « Reprendre la lecture » | 🟡 reprise automatique de la position, sans écran d'accueil | écran d'accueil avec Reprendre (tome et section) |
| Sommaire : 7 tomes, parties dépliables, sections avec premiers mots, section courante surlignée | 🟡 sommaire par tome à partir de 23 titres seulement | sommaire tomes, parties, sections du corpus du site |
| Recherche d'une section par numéro, titre ou premiers mots | ❌ | ✅ |
| Sélecteur de partie dans la barre | ❌ | ✅ |
| Section précédente / suivante (flèches au clavier) | 🟡 page précédente / suivante | sections et pages ; touches de volume en option ➕ |
| Numéro de section, nombre de mots, temps de lecture | ❌ | ✅ |
| Mode Focus (masquer les commandes) | ✅ lecture immersive, commandes au toucher | ✅ |
| Mode paginé et mode continu | ✅ (le site n'a que le défilement) | ✅ avantage Android |
| Passage au hasard | ✅ tirage uniforme, sans déplacer le point de reprise | ✅ bandeau « Revenir à ma lecture » ou « Lire à partir d’ici » |
| Imprimer la section | ❌ | partage ou export PDF de la section ➕ |

### Recherche

| Fonction du site | Application | Cible Android |
|---|---|---|
| Recherche dans les 7 tomes, hors connexion (index par tome) | ✅ FTS4 hors ligne | ✅ |
| Modes : expression exacte / tous les mots / au moins un mot | 🟡 exacte et tous les mots | les trois |
| Filtre par tome | ✅ | ✅ |
| Tri : ordre du roman / pertinence | 🟡 ordre du roman | les deux |
| Mots entiers (coché), accents stricts, casse stricte | ❌ (préfixe, insensible aux accents et à la casse) | les trois options |
| Compteur de sections et de passages trouvés | ❌ | ✅ |
| Extrait et ouverture du passage exact | ✅ la page commence à l'occurrence, surlignée | ✅ avec surlignage |

### Repères, citations, partage

| Fonction du site | Application | Cible Android |
|---|---|---|
| Marquer une section (signet) | ✅ page marquée par un ruban, liste « Signets » dans le sommaire (ADR 0006) ; un signet de page plutôt que de section | ✅ |
| Conserver une citation (sélection, bulle) | ❌ | ✅ |
| Copier avec la référence (citation, référence complète, URL du paragraphe) | ❌ | ✅ même format et même URL que le site |
| Fenêtre « Mes repères » : relire, copier, retirer | ❌ | ✅ |
| Compteur de repères | ⚠️ nombre de signets dans le sommaire ; citations à venir | ✅ |
| Synchronisation des repères avec l'espace adhérent | ❌ | **décision à prendre** (voir § 5) |
| Partager le passage affiché (feuille de partage native) | ❌ | ✅ |

### Références et œuvres d'art

| Fonction du site | Application | Cible Android |
|---|---|---|
| 968 liens de référence soulignés en pointillé doré | ❌ | ✅ à partir du même fichier d'annotations |
| Ouverture de la page de référence (Wikipédia, musée) sans perdre sa place | ❌ | ✅ onglet personnalisé ; fiche hors ligne ➕ |
| Visionneuse des œuvres d'art : cartel, crédit, agrandissement | ❌ | ✅ images embarquées ou téléchargées à la demande (taille à arbitrer) |
| Afficher / masquer les liens | ❌ | ✅ |

### Confort de lecture

| Réglage du site | Application | Cible Android |
|---|---|---|
| Ambiance Ivoire, Sépia, Nuit, Système | ✅ les quatre, couleurs de papier et d'encre reprises du site, choix conservé ; barres système accordées | les quatre |
| Taille du texte (17 à 28 px, 20 par défaut) | ✅ 16 à 32 sp | ✅ |
| Largeur de ligne (48 à 76 caractères, 64 par défaut) | 🟡 marges réglables, largeur plafonnée | réglage en caractères |
| Interligne (1,5 à 2,1 ; 1,78 par défaut) | ✅ 1,25 à 2 | ✅ |
| Composition : Garamond de lecture ou sans sérif | 🟡 Literata seule | Literata, une fonte sans sérif, éventuellement la même Garamond que le site |
| Justifié / aligné à gauche | ✅ avec césure française | ✅ avantage Android |
| Rétablir les réglages | 🟡 profils | ✅ « Restaurer le profil recommandé » |
| Réglages conservés d'une visite à l'autre | ✅ | ✅ |
| Retrait de première ligne, espacement des paragraphes | ✅ (absent du site) | ✅ avantage Android |

### Langues, sources, aide

| Fonction du site | Application | Cible Android |
|---|---|---|
| Interface en 11 langues : français, allemand, anglais, espagnol, hindi, italien, japonais, coréen, néerlandais, portugais, chinois | ❌ français seul, chaînes écrites dans le code | 11 langues, ressources Android |
| « Sources et crédits » par tome : version, fac-similés, contributeurs, empreintes | 🟡 écran de crédits avec les révisions | contenu du site, avec la notice de provenance |
| Note sur le texte | ❌ | ✅ |
| Mode d'emploi illustré (et PDF) | ❌ | aide intégrée |
| Signaler une coquille : contact@amisdeproust.fr | ❌ | ✅ courriel prérempli avec tome et section |
| Les 5 autres œuvres | ❌ | ✅ |

### Ce que l'application peut faire mieux que le site ➕

- Fonctionnement intégral hors ligne : le site n'a pas de service worker ; son guide PDF existe justement pour la lecture hors connexion.
- Pagination réelle, justification avec césure française, Literata embarquée.
- Ouverture directe dans l'application des liens lireproust.fr ou amisdeproust.fr (Android App Links). Le domaine est déjà validé au nom de la SAMP dans la Search Console.
- Lecture à voix haute par la synthèse vocale d'Android, sans réseau.
- Partage d'une citation en image (carte typographiée) en plus du texte.
- Fiches de référence consultables hors ligne (libellé et cartel embarqués).
- Accessibilité : TalkBack, texte à 200 %, cibles de 48 dp (ADR 0003).

## 4. Ordre de réalisation proposé

1. **Corpus unifié** : importer le corpus du site (sections, paragraphes, annotations, provenance) dans la base SQLite embarquée, avec numéro de version et remplacement à la mise à jour. Les identifiants du site deviennent les ancrages.
2. **Navigation par sections** : sommaire complet, sélecteur de partie, section précédente / suivante, numéro et temps de lecture, passage au hasard.
3. **Repères et citations** : signets, citations, copie avec référence, partage, fenêtre Mes repères (base utilisateur séparée).
4. **Recherche complète** : trois modes, trois options, tri par pertinence, compteur, surlignage.
5. **Références** : liens, fiches, visionneuse d'œuvres d'art, bascule afficher / masquer.
6. **Confort** : quatre ambiances, largeur en caractères, choix de fonte, rétablissement.
7. **Autres œuvres**, note sur le texte, sources et crédits complets.
8. **Internationalisation** de l'interface dans les 11 langues du site.
9. **Améliorations propres à Android** : App Links, lecture à voix haute, citation en image.

## 5. Ce que les réponses du projet site imposent à l'application

Source : `docs/produit/reponses-site-donnees-corpus-2026-11-23.md` (réponses du 23 novembre 2026, établies sur le code du site). Les numéros entre parenthèses renvoient à ce document.

- **Les identifiants ne sont pas stables** (B5). `tN-pNNNN` et `tN-sNNN` sont des numéros d'ordre recalculés à chaque import. Les cinq autres œuvres réutilisent aussi `t1-…`.
  - L'application embarque donc un instantané daté du corpus.
  - Un ancrage enregistré comprend `work_id`, l'identifiant du paragraphe, le décalage et une courte empreinte du texte. Cela permet de retrouver la position si les identifiants se décalent lors d'une mise à jour du corpus.
- **Le découpage est automatique** (B4) : sections d'environ 1 850 mots, intertitres `h1/h2` (ou « h2 · h3 »). L'application reprend tel quel le découpage publié et ne le recalcule pas.
- **HTML des paragraphes** (B6) : seulement `em`, `strong`, `sup`, `sub`, `small` et `br`, sans attribut. Le rendu doit refaire les transformations du site :
  - espaces insécables et fines devant la ponctuation ;
  - siècles en petites capitales ;
  - noms propres protégés de la césure ;
  - ajout éditorial entre crochets avec sa note (`t6-p0224`, passage vénitien d'*Albertine disparue*).
- **Recherche** (F21-F22) : l'algorithme du site est entièrement spécifié et transposable en Kotlin (décalages UTF-16 identiques). Pour retrouver les mêmes résultats que le site, l'application appliquera ses règles :
  - normalisation NFC, œ et æ, accents, `lowercase(Locale.FRENCH)` ;
  - mots entiers définis par `\p{L}\p{N}` ;
  - une section par résultat ;
  - score Σ min(n, 8), + 8 en expression exacte ;
  - extrait de 115 caractères de part et d'autre de l'occurrence.
  L'index FTS4 ne servira au mieux qu'à présélectionner les sections. Une présélection est impossible en recherche de sous-chaîne, d'où un parcours complet du texte dont le temps reste à mesurer sur le téléphone.
- **Annotations** (D16) :
  - une seule expression régulière, des chaînes les plus longues aux plus courtes ;
  - sensible à la casse et aux accents ;
  - appliquée au texte concaténé du paragraphe, à travers les balises ;
  - toutes les occurrences sont liées ;
  - priorité à la première fiche dans l'ordre alphabétique des libellés.
- **Citations** (G23) : même gabarit que le site, `« {texte} »\n— Marcel Proust, {référence}.\n{URL}`. L'URL est en `https://www.amisdeproust.fr/…#tome=…&section=…&paragraphe=…`.
- **Repères** (G25-G26) : stockage local au format `items` de l'API du site (`client_id`, `kind`, `payload`, `updated_at`), pour qu'une synchronisation future reste possible sans conversion.
- **Ambiances** (H29) : couleurs exactes d'Ivoire, Sépia et Nuit, et variantes à contraste renforcé. « Système » suit le mode sombre d'Android.
- **Fontes** (H30) : EB Garamond et Inter, toutes deux sous licence OFL 1.1, embarquées avec leur licence, en plus de Literata.
- **Réglages par défaut** (H31-H33) : 20 px, 64 caractères, interligne 1,78, justifié avec césure, liens actifs, Ivoire. Temps de lecture à 220 mots par minute ; « Au hasard » tire uniformément une section et ne déplace pas le point de reprise.
- **Images** (E19) : 91 fichiers pesant 82,6 Mo, ce qui est trop lourd pour un APK. Il faudra des dérivés réduits, dont le poids reste à mesurer.
- **Liens d'application** (G27-G28) : seul `www.amisdeproust.fr` peut être vérifié simplement. `lireproust.fr` redirige en 301, et sa redirection casse les liens profonds : c'est un défaut à corriger côté site.

## 6. Décisions demandées au propriétaire

1. **Corpus du site comme source unique** : je le recommande, sous forme d'instantané daté embarqué dans l'application. Je demande aussi au site d'ajouter `corpus_version`, les empreintes des fichiers et une table de correspondance des identifiants à chaque réimport (B5, B10).
2. **Licence de la transcription** (C11) : six textes dont la dernière révision est postérieure au 7 juin 2023 sont déclarés en CC BY-SA 3.0, alors que la 4.0 s'applique depuis cette date. Point juridique à faire valider, par exemple avec GenIA-L.
3. **Reprise du code, des chaînes des 11 langues et des textes d'aide du site** (A2, C13, I34) : même propriétaire, donc reprise interne. Je recommande la mention « © Société des Amis de Marcel Proust ».
4. **Repères** : stockage local seulement dans le MVP, au format de l'API du site. Synchronisation plus tard, ce qui suppose une authentification par jeton côté site (G26).
5. **Œuvres d'art** : embarquer des dérivés réduits ou les télécharger à la demande. Je mesure d'abord.
6. **Fonte par défaut** : Literata, conformément à la stratégie du projet, ou EB Garamond, par continuité avec le site ? Je propose de trancher au laboratoire typographique sur le S23 Ultra.
7. **Mesure d'audience** : aucune dans l'application (K38), conformément à l'ADR 0001.
8. **Liens d'application** : publier `assetlinks.json` sur `www.amisdeproust.fr` le moment venu (G27).

## Actualités de la SAMP (2 décembre 2026)

Fonction propre à l'application, demandée par le propriétaire : les actualités rédigées dans
l'administration du site s'affichent dans l'application (bandeau pour une actualité importante,
écran « Actualités de la SAMP » dans le sommaire). Toujours actives ; l'application et le fichier
du site sortent ensemble. Voir ADR 0008 et `docs/release/demande-projet-site-actualites.md`.

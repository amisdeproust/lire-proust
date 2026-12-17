# Application Android lireproust — réponses au questionnaire (23/11/2026)

Réponses point par point au questionnaire du développeur de l'application Android (Kotlin, Jetpack Compose, hors ligne). Établies le 23/11/2026 par lecture du code local (`D:\@PROJECTS\SAMP_Site-internet\`, noté `<RACINE>`), des fichiers publics de production et du JS compilé en ligne (`/build/assets/proust-reader-DXWTMitG.js`, `/build/assets/proust-search-worker-N4PHbrrC.js`). Les sources du lecteur (`proust-reader.js`, `proust-search-worker.js`) sont identiques en prod et en recette (md5 vérifié). Chaque réponse cite sa source. **« À décider (Éric) »** signale un point non tranché, avec une recommandation.

Remplace la version de ce document écrite le matin même sans accès au code ; deux affirmations de cette version étaient fausses et sont corrigées ici (application des annotations à travers les balises, et ordre de priorité des annotations : voir D16).

---

## A. Code source et réutilisation

**1. Où est le code ?**
Copie de travail sur le poste d'Éric, `<RACINE>`, avec deux arbres : `prod\httpdocs` (production) et `recette\httpdocs` (recette). Un dépôt Git local existe à la racine (branche `main`, aucun dépôt distant, dernier commit du 09/10/2026) mais il est en retard : `proust-reader.js`, `proust-search-worker.js` et `import_proust_corpus.py` y sont modifiés depuis (`git status`). **La référence est donc l'arbre de travail, pas Git.**
- Lecteur : `resources/js/proust-reader.js`, `resources/js/proust-search-worker.js`, `resources/js/proust-reader-i18n.js`, `resources/css/proust-reader.css`, gabarit `resources/views/ressources/recherche-reader.antlers.html`, routes `routes/web.php` et `routes/proust.php`, `app/Support/ReaderInterface.php`, `app/Support/ProustReaderWorks.php`.
- Chaîne du corpus : `recette\httpdocs\scripts\import_proust_corpus.py` (Recherche), `scripts\import_proust_works.py` (cinq autres œuvres), registre `resources/data/proust/editorial-supplements.v1.json`. Le dossier `scripts/` n'existe que dans l'arbre recette (le motif `scripts` de la liste `exclude:` l'écarte du déploiement).
- Documentation : `recette\httpdocs\docs\PROUST_READER.md` (en partie périmée : chemins `C:\SAMP\`, police « Cormorant Garamond 300 », 1 205 119 mots).

**2. Licence du code, réutilisation.**
Aucune licence déclarée : pas de fichier `LICENSE`, `composer.json` porte encore le nom du squelette (`statamic/statamic`). Le code du lecteur et les scripts sont propres au site ; le cœur Statamic (licence commerciale Pro) n'entre pas dans le lecteur JS ni dans les scripts Python. **À décider (Éric).** Recommandation : l'application étant un produit de la SAMP, la reprise des scripts, de l'algorithme de recherche et des chaînes est une réutilisation interne ; si un tiers développe, une autorisation écrite de la SAMP suffit, sans publier le code sous licence libre.

## B. Chaîne de préparation du corpus

**3. Production des `tome-N.json`.**
`import_proust_corpus.py`, lancé à la main depuis la racine de `recette\httpdocs` (Python 3.12 + `beautifulsoup4`), puis `npm run build` et `php artisan test --filter=ProustReaderTest` (`docs/PROUST_READER.md`, § Régénération). Pour chacun des sept tomes, registre fermé dans le script (`VOLUMES`) :
1. révision courante de la page principale Wikisource par l'API (`prop=revisions`, `rvprop=ids|timestamp|sha1|content`) ; échec si le modèle `TextQuality` n'indique pas « Textes validés » ou « 100% » ;
2. EPUB WS Export : `https://ws-export.wmcloud.org/?lang=fr&format=epub&page=<titre>` ; échec si l'OPF ne déclare pas explicitement « Creative Commons BY-SA 3.0 » avec son URL ;
3. extraction des `h1/h2/h3/p` des chapitres, assainissement, segmentation (B4) ;
4. métadonnées Commons de chaque fac-similé (`prop=imageinfo`), couverture téléchargée ;
5. application des suppléments éditoriaux (B9), écriture de `tome-N.json`, `tome-N.search.json`, `index.json`, `NOTICE.txt`.
Option `--rebuild-search-indexes` : reconstruit index et manifeste à partir des JSON locaux, sans réseau.
**Limite de reproductibilité** : le script prend toujours la révision et l'export *courants* ; il ne sait pas recharger la révision verrouillée (seuls `revision_id` et `epub_sha256` sont conservés, pas l'EPUB). Relancé aujourd'hui, il produirait un autre corpus si Wikisource a changé.

**4. Découpage en 541 sections.**
Automatique, sans correction manuelle (`extract_epub()`). Les paragraphes s'accumulent ; une section est close quand elle atteint 1 850 mots (`TARGET_WORDS`) ou quand l'intertitre change et qu'elle compte déjà 550 mots (`MIN_SECTION_WORDS_BEFORE_HEADING`) ; un bloc de moins de 550 mots avant un intertitre (dédicace, faux-titre) est rattaché à la section suivante. Intertitre = `h1/h2`, ou « h2 · h3 ». Mots comptés par `\b[\w’'-]+\b`. Paragraphes ignorés : moins de 3 caractères ou sans lettre latine. Numérotation globale `number` 1-541, `display_number` sur trois chiffres. Un rééquilibrage manuel avait été envisagé puis mis de côté (`claude/lecteur-proust-chantiers.md`).

**5. Stabilité des identifiants.**
Non garantie. `tN-pNNNN` et `tN-sNNN` sont des numéros d'ordre attribués à chaque import ; un paragraphe ajouté, scindé ou fusionné en amont décale tous les suivants, et les bornes de sections, calculées sur les mots, peuvent bouger. Seul garde-fou : un supplément éditorial vérifie ses voisins (`previous_paragraph_id`, `next_paragraph_id`) et fait échouer l'import si le contexte a changé. Le `corpus_id` change avec la révision (B8) et peut servir de signal. **À décider (Éric).** Recommandation : identifiants figés ; tout réimport accompagné d'une table de correspondance ancien → nouveau, publiée avec le corpus.
Attention : les cinq autres œuvres réutilisent `t1-s…`/`t1-p…` ; un identifiant n'est unique que couplé au `work_id`.

**6. Balises du champ `html`.**
Liste exhaustive autorisée par le script (`ALLOWED_INLINE_TAGS`) : `em`, `strong`, `sup`, `sub`, `small`, `br` (`i` devient `em`, `b` devient `strong`) ; tout attribut est supprimé, toute autre balise est retirée en gardant son contenu. Relevé sur les 12 textes : `sup` 4 630, `em` 2 218, `br` 586, `small` 2 ; ni `strong` ni `sub` ; aucun attribut, aucune entité, aucun caractère hors du plan multilingue de base. *Recherche* seule : `sup` 3 555, `em` 1 047, `br` 69, `small` 1. Les `sup` sont des abréviations (« me » 3 104, « lle » 317, « e », « er »…) ; pas d'appels de note, sauf deux résidus `[1]` et un `[<em>sic</em>]`. `em` peut être imbriqué dans `sup`.
Le lecteur transforme le HTML à l'affichage, et l'application doit faire de même pour un rendu identique (`proust-reader.js`) : espaces insécables avant `:` et `%`, fines avant `; ! ?`, insécables intérieures des guillemets et après `§` (`g()`) ; siècles en chiffres romains en petites capitales (`h()`, `span.proust-century`) ; paragraphes courts (< 110 caractères) entièrement en capitales traités à part ; noms propres protégés de la césure (`span.proust-proper-name`, `hyphens: none`, `white-space: nowrap`) ; ajout éditorial entre crochets avec sa note.

**7. `source_pages`.**
Titres des pages Wikisource (`Page:…djvu/N`) dont le **saut de page** (`.pagenum`/`.ws-pagenum`) tombe à l'intérieur du paragraphe (`sanitize_paragraph()`). Donc vide quand le paragraphe ne contient aucun saut (2 442 paragraphes de la *Recherche*), plusieurs valeurs s'il en contient plusieurs (755). La page d'un paragraphe vide est celle du dernier saut qui le précède. Forcé à `[]` sur l'ajout éditorial. Le lecteur n'utilise pas ce champ.

**8. `corpus_id` et `schema_version`.**
`corpus_id` = UUID v5 (espace de noms URL) de `<wikisource_url>@<revision_id>`, propre à chaque tome ou œuvre et identique dans `tome-N.json` et `tome-N.search.json` : il identifie la révision source, pas une version du corpus (`index.json` n'en a pas). `schema_version` vaut 1 partout, écrit en dur. Une version 2 n'est proposée que pour l'édition anglaise, à l'état de projet privé (`docs/PROUST_ANGLAIS_ARCHITECTURE.md`, `schemas/proust-reader-manifest.v2.json`) ; rien n'est décidé pour le corpus français.

**9. Corrections du texte.**
Le texte Wikisource n'est pas corrigé ; aucune coquille signalée par des lecteurs n'a été reportée, et aucun circuit de signalement n'existe. Seul écart : le registre `editorial-supplements.v1.json` (mis à jour le 15/10/2026) **remplace le contenu** du paragraphe `t6-p0224` (*Albertine disparue*, section `t6-s036`, identifiant conservé) par le passage vénitien transcrit du manuscrit mis au net (BnF, cahier 14, N.A.F. 16721, f° 110-116 r° ; RTP IV, p. 224-226). Le paragraphe porte `editorial_addition` {`id`, `label`, `note`, `source`}, le tome `source.editorial_additions` et une ligne dans `source.transforms`. Aucun reversement à Wikisource. **À décider (Éric)** : un éventuel circuit de coquilles, qui passerait de préférence par une correction sur Wikisource suivie d'un réimport (B5 en montre le coût).

**10. Détecter une nouvelle version.**
Impossible aujourd'hui : ni numéro de version, ni journal. `imported_at` n'est pas mis à jour par `--rebuild-search-indexes` (il reste au 31/08/2026 alors que `tome-6.json` a changé le 15/10). **À décider (Éric).** Recommandation : ajouter à `index.json` un `corpus_version` daté et l'empreinte SHA-256 de chaque fichier, avec un `CHANGELOG` dans `/assets/proust/corpus/`.

## C. Licences et provenance

**11. CC BY-SA 3.0 ou 4.0.**
Le site retient CC BY-SA 3.0 pour une seule raison : les métadonnées de l'EPUB WS Export la déclarent (`dc:rights` : « Creative Commons BY-SA 3.0 », « GNU Free Documentation License »), et le script exige cette déclaration (`transcription_license_from_epub()`). Or les Conditions d'utilisation Wikimedia sont passées à CC BY-SA 4.0 pour les contributions postérieures au 7 juin 2023, les modifications antérieures restant en 3.0. Six des douze textes ont une dernière révision postérieure : Swann (22/07/2023), Guermantes (23/02/2025), Sodome (25/03/2024), *Les Plaisirs et les Jours* (13/03/2024), *Pastiches et Mélanges* (17/03/2024), *Chroniques* (22/03/2024). L'attribution « 3.0 » de ces textes repose donc sur une métadonnée d'export qui n'a pas suivi. **À décider (Éric).** Recommandation, à faire valider (hypothèse juridique non vérifiée) : déclarer CC BY-SA 4.0 pour ces six textes, la 3.0 permettant d'intégrer ses contenus à une adaptation sous 4.0 ; modifier en conséquence le contrôle du script.

**12. `NOTICE.txt` et empreintes.**
Deux versions existent. La production sert l'ancienne, qui affirme « Aucun changement éditorial intentionnel n'est apporté au texte » alors que le corpus de production contient l'ajout de `t6-p0224`. La recette sert la version produite par le script actuel (`write_notice()`), qui signale l'ajout (« section 477 », entre crochets, avec une note). **Écart à corriger : copier la notice de recette en production** (déploiement préparé, non exécuté). Pour l'application, reprendre la version de recette.
Empreintes : « Sources et crédits » affiche `scans[].sha1`, c'est-à-dire le SHA-1 du fichier tel que Commons le fournit (`imageinfo`, `iiprop=sha1`) ; le site ne le calcule pas. Restent dans les manifestes sans être affichés : `epub_sha256` (SHA-256 de l'EPUB téléchargé) et `revision.revision_sha1` (SHA-1 MediaWiki de la révision).

**13. « Sources et crédits », « Note sur le texte », mode d'emploi.**
Aucune licence déclarée sur ces textes, rédigés pour la SAMP (`lang/<langue>/ressources_recherche_reader_guide.php`, `ressources_oeuvres_de_proust.php`, page « Note sur le texte »). **À décider (Éric).** Recommandation : reprise libre dans l'application (même propriétaire), mention « © Société des Amis de Marcel Proust ». Les éléments de « Sources et crédits » issus de Wikimedia (contributeurs, licences, fac-similés) restent soumis à leurs propres licences.

**14. Mention d'attribution des annotations.**
Exacte, telle que servie (`ProustAnnotationsController::LICENSE`) : « Société des Amis de Marcel Proust — annotations hypertextes du lecteur », licence CC BY-SA 4.0, https://creativecommons.org/licenses/by-sa/4.0/. Notice jointe : « Liens posés à l'affichage par la Société des Amis de Marcel Proust ; ils ne font pas partie de la transcription Wikisource, dont le texte n'est pas modifié. » Les reproductions d'œuvres gardent leurs crédits propres (E20).

## D. Annotations

**15. Établissement.**
Automatique puis revu, avec ajouts manuels. Relevés automatiques par modèle de langue sur le texte (œuvres d'art : consigne `deploy-tools/proust_oeuvres/CONSIGNE.md` ; noms propres en deux passes, `claude/lecteur-proust-chantiers.md`), audits et revue éditoriale (`docs/audit-annotations-litteraires-20260904/`, 34 fiches réexaminées), saisie et correction dans le panneau Statamic par le rôle « Annotateur du lecteur Proust » (`docs/GUIDE_ANNOTATEUR_LECTEUR.md`), corrections d'Emily Eells sur les tableaux (01/10/2026). Aucune trace ne montre une relecture humaine de chaque fiche.

**16. Règles d'application** (`recette\httpdocs\resources\js\proust-reader.js`, `compileAnnotations()` et `applyAnnotations()` ; côté serveur, `ProustAnnotationsController`).
- Serveur : fiches publiées de l'œuvre, **triées par libellé en minuscules** ; fiche sans `href` ou sans cible écartée ; cible à `match` vide écartée ; identifiants de `paragraphs`/`exclude` filtrés (`^t\d+-p\d{4}$` ou `^[a-z0-9-]+-p\d{4}$`).
- `match` : espaces réduites à une seule ; ignoré sous 2 caractères.
- Une expression régulière unique : chaînes triées de la plus longue à la plus courte, espace du motif = espace, NBSP ou U+202F ; aucune lettre, marque ou chiffre Unicode juste avant ni juste après ; drapeaux `gu`. **Sensible à la casse et aux accents**, sans normalisation.
- Appliquée, après les transformations typographiques, au **texte concaténé** de chaque `p[data-paragraph]` (texte déjà dans un `<a>` exclu). Une chaîne coupée par une balise (« <em>Vue</em> <em>de Delft</em> ») est donc reconnue et reliée segment par segment.
- **Toutes les occurrences** sont liées.
- Pour une chaîne trouvée, l'emporte la première cible, dans l'ordre du fichier (libellé alphabétique, puis ordre des cibles), dont `paragraphs` est vide ou contient le paragraphe et dont `exclude` ne le contient pas. `paragraphs` vide = tous les paragraphes de l'œuvre. Si aucune cible n'est éligible, pas de lien, et une alternative plus courte n'est pas retentée à cette position.
- Réglage « liens » désactivé : liens rendus inertes.
Le guide de l'annotateur dit « en cas de doublon, la première fiche créée l'emporte » : c'est inexact, c'est la première dans l'ordre alphabétique des libellés.

**17. 968 contre 992.**
Collection `annotations_proust` (prod et recette identiques) : 995 fiches, 994 publiées pour la *Recherche*, 1 dépubliée (`assomption-des-frari-titien`, 01/10/2026). Sur les 994, 26 œuvres d'art n'ont aucune cible dans le texte (présentes au seul catalogue des œuvres) et sont écartées par le contrôleur : il reste 968. Répartition servie : personne 611, artiste 108, livre 93, scène 71, œuvre 63, presse 15, lieu 5, autre 2. Le mode d'emploi (`lang/fr/ressources_recherche_reader_guide.php`, clé `liens_de_reference_p1`, et ses dix traductions) annonce 992, avec un détail dont la somme fait 985 (611 + 108 + 93 + 71 + 87 + 15) : chiffres périmés, à corriger.

**18. Catégories.**
Définies par le champ `kind` du blueprint (`resources/blueprints/collections/annotations_proust/`) : `oeuvre`, `artiste`, `livre`, `scene`, `presse`, `personne`, `lieu`, `autre`. Le lecteur traite une valeur inconnue comme `autre`. Aucune décision ne les fige, aucun changement n'est prévu. Une nouvelle catégorie demanderait le blueprint, la table `ANNOTATION_KIND_KEYS` et onze traductions.

## E. Œuvres d'art reproduites

**19. Images.**
`public/assets/proust/oeuvres/` : 91 fichiers (90 JPEG, 1 PNG), 82 573 953 octets (82,6 Mo), une seule résolution, sans sous-dossier ; le plus lourd fait 20,8 Mo (`piranesi-piazza-del-popolo.jpg`). 90 fiches renseignent une image (89 publiées) ; largeur et hauteur sont dans `image_width`/`image_height`, servis dans `annotations[].image`. Recommandation : produire pour l'application des dérivés plafonnés (par exemple 2 048 px, WebP).

**20. Licences, Google Play.**
Crédit et licence relevés automatiquement dans les métadonnées Commons (`deploy-tools/proust_oeuvres/fetch_images.py` : `LicenseShortName`, `Artist`, `Credit`) et stockés dans `image_credit`/`image_source`. Répartition : 77 « domaine public », 4 CC0, 3 CC BY-SA 3.0, 2 CC BY-SA 4.0, 2 CC BY 2.0, 1 CC BY 2.5, 1 CC BY 3.0/GFDL. Toutes ces licences autorisent la diffusion dans une application, crédit affiché, et pour les BY-SA avec la licence de l'image elle-même. Pas de vérification image par image propre à la diffusion sur Google Play : les notices Commons ont été relues ponctuellement (deux images écartées comme maquette et copie, `claude/retours-emily-tableaux-20261001.md`). Recommandation : un écran de crédits par image dans l'application, et une relecture des 13 images sous licence avant publication.

## F. Recherche

**21. Algorithme** (`recette\httpdocs\resources\js\proust-search-worker.js`, appel dans `search()` de `proust-reader.js`).
- Options et défauts (gabarit en ligne) : mode `phrase` (« Expression exacte », défaut) / `all` (« Tous les mots ») / `any` (« Au moins un mot ») ; périmètre toute l'œuvre ou un tome ; **mots entiers coché** ; accents stricts décoché ; casse stricte décochée ; tri « Ordre du roman » (défaut) ou « Pertinence ».
- Requête : `trim()`, refusée sous 2 caractères.
- Normalisation de la requête et du texte, caractère par caractère avec table de correspondance des positions : NFC ; sans « accents stricts », œ→oe, Œ→OE, æ→ae, Æ→AE, puis NFD et suppression des `\p{M}` ; sans « casse stricte », `toLocaleLowerCase('fr')` (équivalent Kotlin : `lowercase(Locale.FRENCH)`).
- Termes : la requête entière en mode `phrase`, sinon découpe sur `\s+`. Apostrophes et traits d'union ne coupent pas : « l’amour » est un seul terme.
- Mots entiers : `(^|[^\p{L}\p{N}])(terme)(?=$|[^\p{L}\p{N}])`, drapeaux `gu`. Apostrophe et trait d'union font frontière : « amour » trouve « l’amour », « hui » trouve « aujourd’hui ». Sinon, sous-chaîne (`indexOf`, sans chevauchement).
- Espaces insécables : aucune dans l'index (l'import remplace NBSP par une espace et réduit tous les blancs, U+202F compris) ; le surlignage dans la page, lui, ramène NBSP et U+202F à une espace.
- Unité de résultat : **la section**. Retenue si un terme est trouvé (`any`) ou si tous le sont (`all`, `phrase`). Occurrences = somme des comptes ; score = Σ min(compte du terme, 8), + 8 en mode `phrase`.
- Extrait : 115 caractères de part et d'autre de la première occurrence ; paragraphe cible = dernier paragraphe dont le décalage de départ est ≤ à cette position.
- Tri « Pertinence » : score décroissant, puis numéro de section croissant ; « Ordre du roman » : numéro de section. Le tri JS est stable.
Ces règles, transposées en Kotlin, donnent les mêmes résultats : les décalages sont en unités UTF-16 comme en Kotlin, et le corpus ne contient aucun caractère hors du plan de base.

**22. Schéma de `tome-N.search.json`** (`search_index()` dans `import_proust_corpus.py`).
`{schema_version: 1, corpus_id, volume: {number, title}, sections: [{id, number, display_number, heading, text, paragraphs: [[id, offset], …]}]}`. `text` = les `text` des paragraphes joints par `\n` ; `offset` = début du paragraphe dans `text`. Vérifié sur toutes les sections du tome I. Même schéma pour `texte.search.json` des autres œuvres.

## G. Repères, citations et liens

**23. « Copier avec la référence »** (`copyQuote()`, `quoteReference()`, `quoteUrl()`).
Gabarit : `«\u00A0{texte}\u00A0»\n— Marcel Proust, {référence}.\n{URL}`.
- `{texte}` : la sélection, blancs ordinaires (` \t\r\n`) réduits à une espace, NBSP conservées, 3 caractères au minimum.
- `{référence}` = `js_quote_reference` : en français « {œuvre}, {tome}section {numéro} », {tome} = « Tome {romain}, {titre complet}, » (vide pour les œuvres en un volume), {numéro} = `display_number`. Ce libellé suit la langue de l'interface : en anglais, « {work}; {volume}reading section {number} » avec « Volume {roman}, {title}, » (`resources/reader-ui/dynamic/en.json`).
- `{URL}` : l'adresse de la page ouverte, fragment remplacé par `#tome=…&section=…&paragraphe=<paragraphe où commence la sélection>`.
Exemple : `« Longtemps, je me suis couché de bonne heure. »` / `— Marcel Proust, À la recherche du temps perdu, Tome I, Du côté de chez Swann, section 001.` / `https://www.amisdeproust.fr/ressources/oeuvres-de-proust/lire#tome=1&section=t1-s001&paragraphe=t1-p0002`.
Aucune spécification hors du code. « Partager » envoie seulement l'URL, avec un titre « {numéro} — {œuvre} ».

**24. Schéma d'URL.**
Fragment produit (`stateHash()`) : `#tome=N&section=<id>[&paragraphe=<id>]`, dans cet ordre. Lecture tolérante (`URLSearchParams`, ordre libre) ; un identifiant inconnu affiche la section de repli et un avis « lien indisponible ». Chemins : *Recherche* `/ressources/oeuvres-de-proust/lire` ; autres œuvres `/ressources/oeuvres-de-proust/lire/<work_id>` (`plaisirs-et-les-jours`, `pastiches-et-melanges`, `bible-d-amiens`, `sesame-et-les-lys`, `chroniques`), toujours avec `tome=1` ; chacun aussi sous `/<de|en|es|hi|it|ja|ko|nl|pt|zh>/ressources/oeuvres-de-proust/lire…`. Aucun engagement de stabilité, qui dépend de B5. **À décider (Éric).**

**25. API `/reperes`** (`app/Http/Controllers/Members/MemberReaderItemsController.php`, `routes/members.php`).
- `GET /ressources/oeuvres-de-proust/reperes/{work}` : toujours 200, `Cache-Control: private, no-store`. `{member: null | {first_name, display_name}, work, items: [{client_id, kind: "quote"|"bookmark", payload, updated_at}], server_time}`. Vérifié en production : `member: null` hors session.
- `POST` même adresse : session adhérente active, jeton CSRF (`X-CSRF-TOKEN`), 60 requêtes par minute. Corps `{items: [...], deleted: [client_id…]}` ; au plus 300 éléments par envoi, 1 000 repères par œuvre, `payload` ≤ 4 000 octets en JSON, citation ≤ 1 500 caractères ; `client_id` `^[A-Za-z0-9._:-]+$`, 64 caractères au plus. Le plus récent gagne, sur l'horodatage du client.
- `payload` d'une citation : `{id, text, work, volume, volumeTitle, section, displayNumber, heading, paragraph, endParagraph, savedAt, updatedAt}`, `id` = `q-<horodatage base 36>-<5 caractères aléatoires>`. D'un signet : `{section, volume, paragraph, displayNumber, heading, volumeTitle, incipit, savedAt, updatedAt}`, `client_id` = identifiant de section.
- Stockage local du navigateur : `samp.proust-reader.{progress,consultation,bookmarks(v2),quotes,deleted,synced}…`.
Documentation : `deploy-tools/proust_oeuvres/SPEC_REPERES_ADHERENT.md` (spécification de conception) ; le code fait foi.

**26. Synchronisation avec l'espace adhérent.**
L'authentification actuelle (cookie de session du garde `member` et CSRF) ne convient pas à une application. Il n'existe pas d'API à jeton. Une synchronisation future demanderait une authentification par jeton côté site (Laravel Sanctum, par exemple, absent de `composer.json`). **À décider (Éric).** Pour l'immédiat, aucun export ou import n'existe sur le site. Recommandation : adopter comme format d'échange commun le tableau `items` de l'API (`client_id`, `kind`, `payload`, `updated_at`), déjà versionné par usage et que le serveur sait fusionner.

**27. `assetlinks.json`.**
Techniquement possible sur `www.amisdeproust.fr` : `/.well-known/` y est servi (`security.txt` en 200) et un fichier `public/.well-known/assetlinks.json` part avec `deploy.py`. Android exige un fichier servi sans redirection. Or `amisdeproust.fr` (sans `www`) et `lireproust.fr` redirigent tout en 301 : ils ne peuvent être vérifiés que si `/.well-known/assetlinks.json` est exclu de la redirection dans Plesk. Les liens que produit le site (citations, partage) sont tous en `www.amisdeproust.fr` : ce seul hôte suffit. **À décider (Éric)** ; aucun obstacle technique pour `www`.

**28. Redirection de lireproust.fr.**
301 permanente, en `http`, `https` et `www.lireproust.fr` (`curl -I`), vers `https://www.amisdeproust.fr/ressources/oeuvres-de-proust/lire#tome=1&section=t1-s001`. **Défaut relevé** : le chemin demandé est ajouté après le fragment (`lireproust.fr/x` donne `…section=t1-s001x`) ; tout lien profond en `lireproust.fr/…` aboutit donc à l'avis « lien indisponible ». À corriger dans Plesk (redirection sans conservation du chemin).

## H. Affichage et typographie

**29. Ambiances** (`resources/css/proust-reader.css`, compilé `proust-reader-XmyzuiC1.css`).

| Variable | Ivoire (défaut) | Sépia | Nuit |
|---|---|---|---|
| `--reader-paper` (fond) | `#f8f5ed` | `#eee2c8` | `#111824` |
| `--reader-paper-deep` | `#eee8da` | `#dfcfad` | `#182233` |
| `--reader-ink` (titres) | `#26231f` | `#30271d` | `#e8e2d7` |
| `--reader-text-ink` (texte) | `#48433b` | `#4f4131` | `#c2bbae` |
| `--reader-muted` | `#716c62` | `#6c5d49` | `#afa99f` |
| `--reader-navy` | `#16233d` | `#2e2a2b` | `#0a101c` |
| `--reader-gold` (accent) | `#725000` | `#704b04` | `#e0bd62` |
| `--reader-gold-decorative` | `#e4c46e` | `#c89e45` | `#e0bd62` |
| `--reader-rule` | `#26231f29` | `#30271d33` | `#e8e2d72e` |
| `--reader-panel` | `#fffdf7e6` | `#f4ead4eb` | `#141d2bf0` |

« Système » applique Nuit si le système est en mode sombre, Ivoire sinon. Avec `prefers-contrast: more` : Ivoire et Sépia passent à encre et texte `#090909`, atténué `#333`, or `#604200`, filet `#00000073` ; Nuit et Système sombre à encre et texte `#fff`, atténué `#e4e4e4`, or `#ffdc7c`, filet `#ffffff80`. Rôles « titres » et « texte » déduits des noms de variables, non vérifiés élément par élément.

**30. Polices.**
« Garamond de lecture » = **EB Garamond** (pile `"EB Garamond", Garamond, Georgia, serif`, graisse 400) ; « Sans sérif » = **Inter** (pile `Inter, system-ui, sans-serif`) (`applySettings()`). Toutes deux chargées depuis Google Fonts (EB Garamond 400/500 et italique 400 ; Inter 400/500), sans version figée : c'est la version servie par Google. Licence : SIL Open Font License 1.1 pour les deux. Le site emploie aussi Cormorant Garamond et Source Serif 4 hors du texte. `docs/PROUST_READER.md` (« Cormorant Garamond 300 ») est périmé sur ce point. Pour l'application : embarquer les fichiers OFL avec leur licence.

**31. Réglages par défaut.**
Aucune justification documentée au-delà de l'objectif WCAG 2.2 AA (`docs/PROUST_READER.md`). Valeurs (`DEFAULT_SETTINGS`, curseurs du gabarit) : corps 20 px (17 à 28, pas de 1), ligne 64 caractères (48 à 76, pas de 2), interligne 1,78 (1,5 à 2,1, pas de 0,05), Garamond, justifié avec césure française, liens actifs, Ivoire.

**32. Temps de lecture.** 220 mots par minute : `max(1, arrondi(word_count / 220))` minutes par section.

**33. « Au hasard ».** Tirage uniforme parmi toutes les sections de l'œuvre ouverte (541 pour la *Recherche*, tous tomes confondus), sans pondération, ouverture en tête de section ; navigation de « consultation », qui ne remplace pas le point de reprise (`randomSection()`).

## I. Langues de l'interface

**34. Chaînes.**
- `resources/js/proust-reader-i18n.js` : base française des libellés produits par JavaScript ;
- `resources/reader-ui/dynamic/<langue>.json` : traductions de ces libellés (113 clés en anglais) ;
- `resources/reader-ui/static/<langue>.json` : libellés du gabarit (126 clés `ui_…`), tous deux chargés par `app/Support/ReaderInterface.php` ;
- `lang/<langue>/reader.php` (6 clés), `lang/<langue>/ressources_recherche_reader_guide.php` (mode d'emploi), `lang/<langue>/ressources_oeuvres_de_proust.php`.
Onze langues : fr, de, en, es, hi, it, ja, ko, nl, pt, zh. Ni le traducteur ni une licence ne figurent dans les fichiers. **À préciser (Éric)** ; même propriétaire, donc reprise possible, sous réserve de B2.

## J. Autres œuvres et évolutions

**35. Les cinq autres œuvres.**
Même chaîne (`import_proust_works.py`, qui réutilise les fonctions du script principal) et même schéma, avec ces différences : dossier `/assets/proust/works/<work_id>/` contenant `index.json` (`presentation: "standalone"`, `work_id`, `creator`, `creator_credit`, `source_url`, `notice_url`, un seul volume), `texte.json` (avec `work_id` et `source.creator_credit`), `texte.search.json`, `NOTICE.txt` ; catalogue `/assets/proust/works/index.json`. Sections numérotées à partir de 001 dans chaque œuvre ; identifiants `t1-…` partout (voir B5). Sources : pages Wikisource « Les Plaisirs et les Jours », « Pastiches et Mélanges », « La Bible d'Amiens », « Sésame et les lys », « Chroniques (Marcel Proust) ». Textes du domaine public (Proust, mort en 1922 ; Ruskin, mort en 1900, traduit par Proust), transcription déclarée CC BY-SA 3.0, avec la même réserve qu'en C11 pour trois d'entre elles. 180 sections, 2 494 paragraphes au total.

**36. Édition anglaise (Moncrieff).**
Chantier en préparation, non publié, sans calendrier arrêté (`docs/PROUST_ANGLAIS_PILOTAGE.md`). État par tome très inégal ; *Time Regained* (Hudson, 1931) écarté (`withheld`) ; le 1er janvier 2027 déclenche un réexamen au regard du droit américain, pas une autorisation. Schéma proposé : manifeste `schema_version: 2` qui relie des fragments anglais aux paragraphes français (`translation_fragment_ids`, préfixes `en-cksm-…`), repères suffixés par `work_id` et `translation_id` (`docs/PROUST_ANGLAIS_ARCHITECTURE.md`). Les contributions à Wikimedia sont une initiative personnelle d'Éric, distincte de la SAMP. **Calendrier : à décider (Éric).**

**37. Autres évolutions.**
Documentées ou annoncées : l'édition anglaise ; une concordance avec la Pléiade, en attente d'une réponse de Gallimard ; la rubrique « Personnages », dont les citations pointent vers les paragraphes du lecteur (`tome`/`section`/`paragraphe`), prête en recette et suspendue à l'accord écrit d'André Vincens ; la localisation des liens du catalogue des œuvres d'art (`routes/proust.php`). Rien d'autre n'est arrêté.

## K. Mesure d'audience

**38. Matomo.**
Le site l'emploie, avec un choix de l'internaute (`config/matomo.php`, `resources/views/partials/matomo.antlers.html`, `samp-audience-choice.antlers.html`). Rien ne prévoit de mesure dans l'application. **À confirmer (Éric)** ; recommandation : aucune collecte, conformément au cahier des charges.

---

## Écarts relevés sur le site, à traiter

1. `NOTICE.txt` de production périmé (C12) : copier celui de recette et déployer. Préparé le 23/11, non exécuté (opération refusée dans la session).
2. Redirection `lireproust.fr` qui ajoute le chemin après le fragment (G28) : réglage Plesk.
3. Mode d'emploi, 11 langues : chiffres des annotations périmés (D17), règle de priorité inexacte dans le guide de l'annotateur (D16).
4. `docs/PROUST_READER.md` périmé : chemins, police, nombre de mots (1 205 994 et non 1 205 119).
5. Dépôt Git en retard sur l'arbre de travail (A1).

Sources externes : Signpost Wikipédia du 19/06/2023 (Conditions d'utilisation Wikimedia en vigueur au 7 juin 2023, passage à CC BY-SA 4.0) ; Creative Commons, « Wikipedia Moves to CC 4.0 Licenses » (29/06/2023) ; Android Developers, « Troubleshoot App Links » (assetlinks.json servi sans redirection) ; licences OFL 1.1 d'EB Garamond et d'Inter (fontsquirrel.com, github.com/rsms/inter).

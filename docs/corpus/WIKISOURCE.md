# Corpus Wikisource

## Edition de travail

La page Wikisource consolidée présente *À la recherche du temps perdu* dans l’édition Gallimard 1946 en sept tomes :

- page de l’œuvre : <https://fr.wikisource.org/wiki/À_la_recherche_du_temps_perdu>
- page auteur et état des volumes : <https://fr.wikisource.org/wiki/Auteur:Marcel_Proust>
- transcription de *Du côté de chez Swann* sur une page : <https://fr.wikisource.org/wiki/Du_côté_de_chez_Swann/Texte_entier>

La page consolidée est classée « Textes validés ». La page auteur distingue toutefois des volumes « texte validé » et d’autres « relu et corrigé ». Le pipeline conserve donc l’état et la révision de chaque page au lieu de présenter le corpus comme une édition critique homogène.

## Réutilisation

Le texte de Proust est dans le domaine public selon la règle générale applicable aux auteurs décédés avant 1956 présentée par la BnF. Les pages Wikisource affichent en outre une licence Creative Commons Attribution–Partage dans les mêmes conditions et les Conditions d’utilisation de Wikimedia demandent de vérifier la licence de la page, d’attribuer les contributeurs via un lien vers la page/historique et d’indiquer les modifications.

Application pratique retenue :

- le code de l’application garde sa propre licence ;
- le paquet corpus et les corrections dérivées de Wikisource sont distribués séparément sous CC BY-SA 4.0, sauf conclusion juridique différente ;
- l’écran « Sources et licences » contient les URL des pages, les révisions, la licence et la mention des transformations ;
- le manifeste de build conserve les empreintes et révisions de toutes les sources ;
- aucune préface, note ou illustration moderne n’est importée sans examen spécifique.

## Crédits présentés dans l’application

L’écran « À propos — Crédits, sources et licences », accessible depuis le sommaire,
identifie Eric Unger comme concepteur et développeur. Il distingue explicitement :

- l’œuvre originale de Marcel Proust, dans le domaine public ;
- la transcription et les corrections collaboratives des contributeurs de
  Wikisource en français, sous CC BY-SA 4.0 ;
- les transformations techniques et éditoriales opérées pour le lecteur ;
- les sept révisions Wikisource exactes verrouillées dans le corpus ;
- Literata et sa SIL Open Font License 1.1.

Les liens vers l’œuvre, chaque révision, la licence CC BY-SA 4.0 et la licence de la
police restent consultables depuis cet écran. La présentation n’implique aucune
approbation de l’application par Wikisource, ses contributeurs ou la Wikimedia
Foundation.

Cette note est un cadrage de conformité, pas un avis juridique.

## Acquisition reproductible

Le service d’export EPUB de Wikisource peut être protégé par un mécanisme anti-automatisation. Le pipeline utilise donc l’API MediaWiki publique et les pages « Texte entier », avec un `User-Agent` explicite et une cadence modérée.

Commande prévue :

```powershell
python tools/corpus/import_wikisource.py --manifest tools/corpus/wikisource_manifest.json --out build/corpus
```

Le résultat comprend un JSONL par tome et `manifest.lock.json`, qui verrouille les révisions, tailles, nombres de blocs et empreintes SHA-256.

## Navigation éditoriale

Le sommaire général de Wikisource ne constitue pas une autorité suffisante pour la
hiérarchie de l’œuvre. Il transforme parfois les volumes matériels de l’édition
Gallimard 1946 numérisée en « parties » intellectuelles. C’est notamment faux pour
*À l’ombre des jeunes filles en fleurs* et *Le Côté de Guermantes*.

La navigation du lecteur suit donc la structure publiée, recoupée avec les notices de
la BnF et les fac-similés ou transcriptions d’éditions anciennes :

| Tome | Sections proposées dans le lecteur |
| --- | --- |
| *Du côté de chez Swann* | Première partie — Combray (I, II) ; Deuxième partie — Un amour de Swann ; Troisième partie — Noms de pays : le nom |
| *À l’ombre des jeunes filles en fleurs* | Première partie — Autour de Mme Swann ; Deuxième partie — Noms de pays : le pays |
| *Le Côté de Guermantes* | Première partie ; Deuxième partie (chapitres premier et deuxième, avec leurs titres analytiques) |
| *Sodome et Gomorrhe* | Première partie, avec son sous-titre ; Deuxième partie (chapitres premier à quatrième, avec leurs titres analytiques) |
| *La Prisonnière* | Vie en commun avec Albertine ; Les Verdurin se brouillent avec M. de Charlus ; Disparition d’Albertine |
| *Albertine disparue* | Le chagrin et l’oubli ; Mademoiselle de Forcheville ; Séjour à Venise ; Nouvel aspect de Robert de Saint-Loup |
| *Le Temps retrouvé* | Tansonville ; M. de Charlus pendant la guerre ; ses opinions, ses plaisirs ; Matinée chez la princesse de Guermantes |

Les titres analytiques authentiques restent des libellés secondaires : ils ne créent
pas artificiellement de nouveaux chapitres. Chaque entrée possède un ancrage vérifié
`(volume, ordinal, caractère)` dans la révision verrouillée et ne modifie jamais le
texte du corpus. Les tests instrumentés contrôlent le nombre, l’ordre, les niveaux et
les points d’entrée des sept tomes.

Références de contrôle :

- BnF, *À l’ombre des jeunes filles en fleurs* « en deux parties » : <https://catalogue.bnf.fr/ark:/12148/cb119662421>
- BnF, *Le Côté de Guermantes* : <https://catalogue.bnf.fr/ark:/12148/cb14518899t>
- BnF, *Sodome et Gomorrhe* : <https://catalogue.bnf.fr/ark:/12148/cb13604863p>
- sommaire général Wikisource, utile pour le corpus mais non normatif pour les divisions : <https://fr.wikisource.org/wiki/À_la_recherche_du_temps_perdu>


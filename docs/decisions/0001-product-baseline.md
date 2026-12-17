# ADR 0001 — Socle produit du MVP

- Statut : accepté
- Date : 2026-08-30
- Décideur produit : commanditaire
- Responsable technique : orchestrateur Codex

## Contexte

Le lecteur doit offrir une qualité typographique supérieure, une navigation précise et une recherche hors ligne dans l’intégralité d’*À la recherche du temps perdu*. Les décisions ci-dessous lèvent les ambiguïtés qui empêchaient le lancement de l’implémentation.

## Décisions

### Corpus

La première base de travail sera la transcription Wikisource consolidée de l’édition Gallimard 1946 en sept tomes. L’application affichera explicitement l’édition, la provenance, la date d’acquisition et les conditions de réutilisation. Le corpus sera versionné et licencié séparément du code.

Cette décision ne vaut pas validation juridique définitive de chaque élément éditorial. Le manifeste de release devra conserver les révisions Wikisource, l’attribution et les éventuelles modifications.

### Distribution du texte

Le texte intégral et l’index seront inclus dans le paquet initial tant que leur taille compressée demeure raisonnable. Une porte de décision sera appliquée après génération du premier paquet : mesurer l’APK/AAB, le temps d’installation et le temps de première ouverture avant d’envisager un paquet de contenu séparé.

### Modes de lecture

Le MVP comportera :

1. un mode continu vertical ;
2. un mode paginé horizontal.

La pagination est dynamique : une « page » dépend de la taille d’écran, des marges, de la fonte, de la taille optique, du corps, de l’interligne et de l’échelle d’accessibilité. Les positions canoniques restent des ancrages textuels, jamais des numéros de page.

Le moteur de pagination calcule une carte `PageMap` pour une fenêtre de texte et une signature de mise en page :

```text
LayoutSignature = viewport + insets + font file/version + axes + font size
                  + line height + paragraph spacing + alignment + hyphenation
```

La carte est mise en cache pour la page courante et ses voisines. Un changement de signature invalide le cache et restaure le même `TextAnchor`.

### Vie privée

Le MVP est local et privé : aucun compte, aucune synchronisation et aucune collecte de contenu lu. Les préférences, signets, historique et positions restent sur l’appareil. Toute télémétrie future sera distincte, minimale et soumise à consentement.

### Personnalisation typographique

Le réglage par défaut est un profil curaté, testé sur appareils physiques. Un panneau avancé permet ensuite de modifier notamment la fonte, le corps, l’interligne, les marges, l’alignement, la césure, le retrait de paragraphe et le thème.

Le profil curaté reste toujours restaurable en une action.

### Appareils

Le Galaxy S23 Ultra est le premier appareil physique de référence. Le laboratoire devra ensuite couvrir au moins un autre Samsung ou appareil Android milieu de gamme, un écran de densité plus faible et plusieurs tailles/échelles de texte.

## Conséquences techniques

- L’interface de lecture expose les deux modes dès la première itération.
- Le modèle `TextAnchor` est indépendant de la mise en page.
- Le composant de lecture est abstrait derrière un `ReaderEngine` afin de comparer Compose et `StaticLayout`.
- L’import du corpus produit simultanément les blocs d’affichage, les métadonnées de provenance et la forme normalisée destinée à FTS.
- Le paquet corpus doit être reproductible et accompagné d’un fichier de verrouillage des révisions.

## Critères de réouverture

Cette décision sera revue si :

- le corpus et l’index rendent le paquet initial disproportionné ;
- le mode paginé ne peut pas atteindre la fluidité ou l’accessibilité requise sur les appareils de référence ;
- une vérification juridique impose une autre édition ou d’autres modalités d’attribution ;
- la couverture API 26 devient incompatible avec le public visé.


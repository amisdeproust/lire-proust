# 0003 — Cadre de qualité UX du lecteur

## Statut

Adopté le 31 août 2026 à la suite d’une revue des recommandations Android, Google,
W3C, DAISY, BBC GEL et de travaux sur la lecture numérique.

## Objectif

La qualité de ProustReader ne peut pas être déduite de la seule conformité visuelle
à Material Design. Elle doit être démontrée par la clarté des parcours, la lisibilité
du texte, l’accessibilité, la continuité de navigation et des mesures sur appareil.

## Décisions de produit

### Lecture calme, commandes à la demande

- Le texte est le seul contenu permanent, avec une progression très discrète.
- Un toucher dans la page révèle une surcouche temporaire.
- La surface de lecture conserve la même géométrie sur presque toute la hauteur :
  l'apparition de la surcouche ou des barres système ne repagine jamais le texte.
- Les commandes et les barres système sont superposées temporairement ; seules de
  petites marges typographiques permanentes et les découpes physiques sont réservées.
- La surcouche regroupe sommaire et repère de section, recherche, typographie,
  progression de volume et commandes de page explicites.
- Les gestes ne constituent jamais l’unique moyen d’accomplir une action.
- Le mouvement explique une transition ; il ne décore pas et reste court.

Cette application volontairement calme de Material 3 Expressive utilise couleur,
forme, taille, mouvement et regroupement pour hiérarchiser les actions, conformément
aux conclusions de la [recherche Google sur Material 3 Expressive](https://design.google/library/expressive-material-design-google-research?pubDate=20250521).

### Position et navigation structurelles

- La position canonique est un ancrage texte `(volume, ordinal, caractère)`, jamais
  un numéro de page dépendant de l’écran.
- La position et les réglages sont restaurés après recréation ou redémarrage.
- Le sommaire suit l’ordre du corpus et expose les titres de chaque volume.
- Une fin de fenêtre technique n’est jamais présentée comme une fin de volume.
- La progression affichée est calculée sur le volume complet.

Ces règles suivent les attentes des systèmes de lecture EPUB concernant sommaire,
recherche intégrale, personnalisation, navigation sans piège et exposition aux
technologies d’assistance : [EPUB Reading Systems 3.3](https://www.w3.org/TR/epub-rs-33/).

### Typographie

- Literata est embarquée localement comme police de lecture ; l’application reste
  intégralement utilisable hors ligne.
- Le profil littéraire emploie justification et césures françaises.
- Un profil accessible au fer à gauche et sans césure est proposé : la justification
  n’est pas imposée aux personnes qu’elle gêne.
- Corps, interligne, marges, espace entre paragraphes et retrait sont configurables.
- Les titres sont centrés, hiérarchisés et exposés comme titres aux services
  d’accessibilité.
- En paysage et sur grand écran, la colonne reçoit une largeur maximale au lieu
  d’être étirée.

Le plafond de 80 caractères et la possibilité de personnaliser couleurs, largeur,
espacements et alignement viennent de [WCAG — Visual Presentation](https://www.w3.org/WAI/WCAG22/Understanding/visual-presentation).
La justification doit tenir compte des césures et règles de coupure, comme le rappelle
[W3C Internationalization](https://www.w3.org/International/articles/typography/justification.en).

### Accessibilité et ergonomie

- Chaque action tactile offre une cible d’au moins 48 × 48 dp.
- Contraste minimal : 4,5:1 pour le texte courant, 3:1 pour grand texte et éléments
  graphiques.
- L’interface reste fonctionnelle à 200 % de taille de texte et dans une fenêtre
  compacte de 320 dp de large.
- Les contrôles personnalisés possèdent rôle, libellé et état compréhensibles.
- Les zones système, encoches, clavier et navigations gestes/trois boutons ne
  recouvrent aucune action essentielle.

Références : [Android Accessibility](https://developer.android.com/design/ui/mobile/guides/foundations/accessibility),
[Android Core app quality](https://developer.android.com/docs/quality-guidelines/core-app-quality),
[WCAG 2.2 — Reflow](https://www.w3.org/WAI/WCAG22/Understanding/reflow.html) et
[WCAG 2.2 — Target Size](https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum).

## Portes de qualité

Une étape d’interface n’est terminée que si :

1. le parcours est couvert par un test Compose ou une recette explicitement décrite ;
2. les cibles tactiles et descriptions sont contrôlées ;
3. portrait, paysage, police système 100/130/200 % et largeur compacte ne tronquent
   ni contenu ni action ;
4. API 26 et API 36 passent la recette fonctionnelle ;
5. le S23 Ultra valide rendu, atteignabilité et comportement One UI ;
6. les P95/P99 de rendu sont relevés sur les parcours pagination, défilement et
   recherche avec `FrameTimingMetric` ou `dumpsys gfxinfo` ;
7. une capture de référence permet de détecter les régressions visuelles.

Les métriques suivent la documentation Android
[Macrobenchmark](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics).

## Conséquence méthodologique

Les futures modifications suivent cet ordre : intention fonctionnelle, prototype,
contrôle sur appareil, implémentation, tests fonctionnels et d’accessibilité, puis
mesure de performance. Une interface simplement « propre » ou techniquement présente
n’est pas déclarée aboutie.

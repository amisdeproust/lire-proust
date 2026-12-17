# 0002 — Langage visuel et ergonomique

## Statut

Adopté le 31 août 2026.

## Intention

ProustReader est un instrument de lecture, pas une vitrine de marque. La forme suit la fonction : chaque élément visible doit aider à lire, à se situer ou à agir. Tout élément redondant doit disparaître.

## Principes

- Le texte est toujours l’élément principal de l’écran.
- Le titre général de l’œuvre n’est pas répété pendant la lecture.
- Les commandes fréquentes sont explicites, accessibles et tactiles ; les gestes restent disponibles comme raccourcis.
- La position dans le volume est représentée par une progression réelle, calculée en caractères, et non par la taille de la fenêtre locale chargée.
- Les formes sont souples et largement arrondies, avec des cibles tactiles d’au moins 48 dp.
- La palette associe un parchemin chaud à des violets et mauves sobres. La couleur signale la sélection, l’action et la progression ; elle ne décore pas arbitrairement.
- Les composants partagent les mêmes rayons, couleurs, espacements et états d’interaction.
- L’interface doit s’adapter au portrait, au paysage et aux différentes densités sans placer de commande dans une zone système.

## Direction visuelle initiale

- Fond de lecture : parchemin chaud.
- Encre : brun-noir à fort contraste.
- Couleur principale : violet profond.
- Couleur secondaire et surfaces de commande : mauve et brume mauve.
- Navigation paginée : deux commandes circulaires, compteur compact et barre de progression discrète.

## Conséquences

Les prochains travaux d’interface doivent être jugés sur appareil physique et sur émulateurs API 26 et API 36. Une fonction techniquement présente mais difficile à découvrir, incohérente ou disgracieuse n’est pas considérée comme terminée.

Le cadre de validation et les sources de référence sont détaillés dans
[0003 — Cadre de qualité UX du lecteur](0003-ux-quality-framework.md).

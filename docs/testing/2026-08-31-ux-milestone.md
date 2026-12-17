# Recette UX — 31 août 2026

## Périmètre

Recette du lecteur immersif, de Literata, de la navigation structurelle, de la
recherche hors ligne, de la persistance et du laboratoire typographique.

## Matrice exécutée

| Cible | Profil | Résultat |
|---|---|---|
| Samsung Galaxy S23 Ultra SM-S918U1 | Android 16 / QHD+ | 10/10 tests instrumentés |
| Émulateur `Proust_API26` | Android 8 / API 26 / 1080×1920 / 420 dpi | 10/10 tests instrumentés |
| Émulateur `Proust_API36_HighDensity` | Android 16 / API 36 / haute densité | 10/10 tests instrumentés |
| Émulateur API 36 | texte système 200 % | 10/10 tests instrumentés |
| Émulateur API 36 | paysage + texte 200 % | 5/5 parcours UI après correction de l’ancrage de recherche |

La suite couvre les sept volumes, le sommaire, la recherche normale/exacte et
filtrée, le passage Pages/Continu, les commandes explicites, les cibles de 48 dp,
la position/réglages persistants et l’ouverture d’une occurrence dans son contexte.

## Mesures S23 Ultra

Mesures sur APK debug, donc indicatives et non comparables à une future build release :

- lancement à froid après installation : 661 ms (`am start -W`) ;
- mémoire totale PSS après ouverture : environ 174 Mo ;
- parcours de 12 changements de page, 441 images : 1,59 % d’images irrégulières ;
- P50 6 ms, P90 10 ms, P95 12 ms, P99 18 ms ;
- aucune VSync manquée, aucun upload bitmap lent, aucune commande de dessin lente.

Les premières images de démarrage, qui incluent ouverture du corpus et chargement
des polices, sont volontairement séparées de la mesure stable.

## Défauts révélés et corrigés par la recette

- sélection parfois ambiguë entre page visible et page préchargée dans les tests ;
- clavier restant affiché après l’ouverture d’un résultat en profil extrême ;
- recherche ancrée au début du paragraphe au lieu de l’occurrence exacte ;
- absence d’icône et libellé d’application difficile à retrouver dans le lanceur.

## État de sortie

`testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` et `lintDebug`
doivent être verts avant remise de l’APK sur le S23. Les captures de référence sont
conservées dans `app/build/reports/` et ne sont pas destinées à être versionnées.

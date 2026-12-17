# Icône de l'application

- **Image** : portrait de Marcel Proust aux couleurs irisées, `app/src/main/res/drawable-nodpi/ic_launcher_proust_portrait.png` (1 254 × 1 254 px, fond transparent).
- **Auteur** : Eric Unger, qui l'a créée pour l'application de la SAMP. Il l'a déclaré le 23 novembre 2026.
- **Décision** : le 23 novembre 2026, le propriétaire a confirmé que l'application garde cette icône.
- **Composition** :
  - icône adaptative : portrait posé sur un fond violet `#68416F` (`@color/launcher_background`), avec une marge de 10 dp qui garde le visage dans la zone sûre de tous les masques de lanceur ;
  - icône ronde pour les versions d'Android antérieures aux icônes adaptatives : même composition (`ic_launcher_legacy.xml`).
- **Couche monochrome** (icônes à thème, Android 13 et plus) : `ic_launcher_proust_monochrome.png`.
  - Elle est produite par `tools/design/icone_monochrome.py`, qui tire l'opacité des traits sombres du portrait.
  - Android n'utilise que l'opacité de cette couche. Le portrait couleur repris tel quel n'aurait donc donné qu'une silhouette pleine, comme le faisait la version d'août.
- **Reste à faire** :
  - valider le nom de l'application (jalon H) ;
  - préparer l'icône 512 × 512 et le visuel promotionnel exigés par Google Play.

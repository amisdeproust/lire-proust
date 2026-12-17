# Lire Proust — lecteur Android

Application Android native dédiée à la lecture d’*À la recherche du temps perdu*.

État actuel : prototype fonctionnel validé sur Samsung Galaxy S23 Ultra. Le corpus
intégral est embarqué et l’expérience reste locale, privée et utilisable hors ligne.

## Décisions structurantes

- Kotlin et Jetpack Compose pour l’application.
- Android 8.0 / API 26 minimum, sous réserve de la matrice d’appareils finale.
- Corpus Wikisource versionné et attribué, séparé juridiquement du code.
- Lecture hors ligne sans compte.
- Profil typographique curaté par défaut, réglages avancés facultatifs.
- Samsung Galaxy S23 Ultra comme premier appareil physique de référence.
- Literata embarquée localement, justification et césures françaises par défaut.
- Position canonique indépendante de la pagination et réglages persistants.

Voir [`docs/decisions/0001-product-baseline.md`](docs/decisions/0001-product-baseline.md) et [`docs/corpus/WIKISOURCE.md`](docs/corpus/WIKISOURCE.md).

## Construire l’application

La chaîne corpus est autonome en Python. Après génération de la base, celle-ci
est copiée dans `app/src/main/assets/databases/proust-corpus.db` avant le build.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

Pour construire également la recette instrumentée, puis l’exécuter sur un appareil
ou un émulateur connecté :

```powershell
.\gradlew.bat assembleDebugAndroidTest connectedDebugAndroidTest
```

## Utiliser le lecteur

- Touchez la page pour révéler ou masquer les commandes.
- Le bouton de sommaire ouvre les sept volumes, les modes Pages/Continu et les
  titres du volume courant.
- Les flèches arrondies changent explicitement de page ; le repère mauve indique
  l’avancement réel dans le volume.
- Le ruban pose ou retire un signet sur la page affichée ; la liste « Signets » du
  sommaire rouvre chaque page marquée (signets enregistrés sur l’appareil seulement,
  voir [`docs/decisions/0006-signets-locaux.md`](docs/decisions/0006-signets-locaux.md)).
- La loupe ouvre la recherche intégrale hors ligne, insensible aux accents ; un
  résultat ouvre la page qui commence par l’occurrence.
- `Aa` ouvre les profils et réglages typographiques avec aperçu en direct.

Voir également [`docs/decisions/0003-ux-quality-framework.md`](docs/decisions/0003-ux-quality-framework.md)
pour les principes UX et portes de qualité désormais appliqués.

# 0004 — Version iPhone et iPad, compilation et tests en ligne

## Statut

Proposé le 23 novembre 2026. Le principe a été accepté par le propriétaire le même jour (« ok. go ! »).

Précisions apportées le même jour :

- le compte GitHub est un compte propre à la SAMP ;
- **hypothèse de travail : l'application est gratuite**, sans achat intégré.

## Contexte

- Le propriétaire souhaite une version iPhone (et iPad) de l'application, testée comme la version Android par des adhérents de la SAMP.
- Il ne veut pas être sollicité pour les essais courants. Lancer des scripts, copier des fichiers ou prendre des captures à la main coûte trop de temps.
- Compiler pour iPhone exige Xcode, donc macOS. macOS n'est autorisé par sa licence que sur du matériel Apple, ou sur des Mac loués à des développeurs (période minimale de 24 heures, clause « Leasing for Permitted Developer Services » ajoutée avec Big Sur). Une machine virtuelle macOS sur ADONIS est donc exclue.
- L'iPad du propriétaire permettrait de compiler avec Swift Playgrounds, mais seulement du code Swift, et il faudrait sa présence à chaque essai : solution écartée.
- Compose Multiplatform est stable sur iOS depuis sa version 1.8.0 (mai 2025). L'interface Compose de l'application peut donc être partagée entre Android et iOS.

## Décision

1. **Code partagé** : l'application évolue vers Kotlin Multiplatform et Compose Multiplatform.
   - Partagés : le modèle de lecture, la recherche, la navigation par sections et l'interface.
   - Propres à chaque système : l'accès à SQLite, les préférences, le partage et l'ouverture de liens.
   - La migration est progressive, module par module, et chaque étape garde la version Android compilable et testée.
2. **Compilation et tests sur les machines hébergées par GitHub**, dans un dépôt privé qui sert de miroir au dépôt central d'ADONIS. Le dépôt d'ADONIS reste la référence.
   - Linux : compilation Android, tests unitaires, analyse, tests instrumentés sur émulateur et captures du parcours de contrôle (`.github/workflows/android.yml`).
   - macOS : compilation iOS, tests et captures sur le simulateur iPhone et iPad, puis envoi à TestFlight quand le compte Apple de la SAMP existe (flux à ajouter).
   - L'agent lance ces exécutions et examine lui-même les résultats et les captures.
3. **Tests par les adhérents**
   - Android : test interne de Google Play, gratuit pour les testeurs même si l'application est payante, 100 testeurs au plus.
   - iPhone et iPad : TestFlight, testeurs externes invités par adresse électronique ou par lien public, 10 000 au plus.

## Conséquences

- **Coût** : un dépôt privé dispose chaque mois d'un crédit inclus (12 dollars sur l'offre gratuite de GitHub en novembre 2026). Le macOS hébergé est facturé 0,062 dollar la minute. Par défaut, le plafond de dépenses à 0 dollar bloque tout dépassement.
- **Démarches uniques du propriétaire** :
  - créer le compte GitHub de la SAMP (vérification anti-robot, mot de passe, code de confirmation) et le relier à Claude ;
  - inscrire la SAMP au programme développeur Apple (vérification d'identité).
- **Gratuité et Apple** : avec une application gratuite, la SAMP peut demander l'exonération de la cotisation de 99 dollars, au moment de l'inscription. Apple exige :
  - une organisation à but non lucratif reconnue (par exemple, en Europe, par un registre local des associations) ;
  - l'absence de contrat pour applications payantes ;
  - l'absence de vente de biens ou services numériques dans l'application.
- **Gratuité et Google** : une application proposée gratuitement sur Google Play ne peut plus devenir payante. Pour la vendre, il faudrait publier une nouvelle application, sous un autre nom de paquet. Le choix « gratuite » ne sera donc fait dans la Play Console qu'au moment de la publication.
- **Script d'ADONIS** : `tools/adonis/Preparer-Emulateurs.ps1` reste disponible, mais n'est plus nécessaire aux essais courants.

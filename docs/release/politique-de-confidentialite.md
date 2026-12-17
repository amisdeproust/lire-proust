# Politique de confidentialité de l'application « Lire Proust »

*Version 2 du 2 décembre 2026 : ajout des actualités de la SAMP (ADR 0008), à relire par le
propriétaire. La version 1, relue le 2 décembre 2026, ne décrivait pas les actualités ; comme
l'application et le fichier des actualités sortent ensemble, c'est cette version 2 qui doit être
publiée. Adresse proposée :
https://www.amisdeproust.fr/ressources/oeuvres-de-proust/application/confidentialite, à côté
des pages du lecteur (`…/lire`, `…/note-sur-le-texte`) ; `…/application` pourra présenter
l'application et ses liens de téléchargement. Lien à ajouter vers les mentions légales du site
(https://www.amisdeproust.fr/mentions-legales-samp). Google Play exige cette
adresse même pour une application qui ne collecte aucune donnée. Ce texte décrit le
comportement réel de l'application au commit indiqué en fin de document ; il n'est pas un avis
juridique.*

---

**Lire Proust** est une application de lecture d'*À la recherche du temps perdu* de Marcel
Proust, éditée par la Société des Amis de Marcel Proust et des Amis de Combray (SAMP),
association reconnue d'utilité publique, 4 rue du Docteur Proust, 28120 Illiers-Combray.

## En bref

L'application ne vous demande aucune donnée personnelle, ne suit pas votre lecture et ne vend
rien. Elle fonctionne sans compte et sans publicité, et la lecture ne demande aucune connexion.
Sa seule connexion sert à recevoir les actualités de la SAMP, comme décrit ci-dessous.

## Ce que l'application enregistre, et où

Pour que vous retrouviez votre lecture, l'application enregistre **sur votre appareil
seulement** :

- votre dernière position de lecture (volume et passage) et le mode de lecture choisi ;
- vos réglages d'affichage (taille du texte, interligne, marges, ambiance Ivoire, Sépia ou Nuit) ;
- vos signets (passage marqué, premiers mots, date) ;
- les dernières actualités reçues et la liste de celles que vous avez déjà vues.

Ces informations ne quittent jamais l'appareil du fait de l'application. Celle-ci ne contient
aucun outil de mesure d'audience, de publicité ou de rapport d'incident. La SAMP n'y a pas
accès.

## Actualités de la SAMP

Pour afficher les actualités de l'association, l'application consulte un fichier public du site
www.amisdeproust.fr : au plus une fois par jour, et seulement quand elle est ouverte. Cette
consultation fonctionne comme l'affichage d'une page web : votre appareil transmet au serveur du
site son adresse IP et une mention technique qui indique l'application et sa version (par
exemple « LireProust/1.0.0 (Android) »).

Rien d'autre n'est transmis : ni identifiant, ni cookie, ni information sur votre lecture
(volume, position, recherches, signets, réglages). Le serveur du site conserve ces informations
dans ses journaux techniques pendant [durée à confirmer par le projet du site], pour assurer son
fonctionnement et sa sécurité ; elles ne servent ni à la mesure d'audience ni à vous identifier.

Les actualités font partie du fonctionnement de l'application et ne se désactivent pas. Sans
connexion, l'application fonctionne normalement et affiche les dernières actualités reçues. Le
lien « Lire la suite » d'une actualité ouvre le site de la SAMP dans votre navigateur ; les
règles de ce site s'appliquent alors.

## Sauvegarde Android

Si vous avez activé la sauvegarde de votre appareil auprès de Google, Android peut y inclure
ces réglages, votre position et vos signets, afin de les restaurer sur un nouveau téléphone.
Cette sauvegarde relève de votre compte Google et de vos réglages Android ; la SAMP n'y a pas
accès. Vous pouvez la désactiver dans les paramètres de votre appareil.

## Effacer vos données

Vous pouvez retirer vos signets dans l'application. Pour tout effacer, désinstallez
l'application ou videz son stockage depuis la page de l'application dans les paramètres
d'Android (le libellé exact varie selon le fabricant).

## Enfants

L'application ne demande aucune donnée personnelle et ne crée aucun profil, y compris pour les
enfants.

## Le texte et ses sources

Le texte de Proust est dans le domaine public. La transcription utilisée provient de Wikisource
(édition Gallimard de 1946), sous licence Creative Commons Attribution – Partage dans les mêmes
conditions (CC BY-SA). Les sources, révisions et licences sont indiquées dans l'écran
« Crédits » de l'application.

## Modifications

Si le fonctionnement de l'application change d'une manière qui touche vos données, cette page
sera mise à jour avant la diffusion de la version concernée, avec la date de mise à jour.

## Contact

Société des Amis de Marcel Proust et des Amis de Combray — contact@amisdeproust.fr.
Mentions légales : https://www.amisdeproust.fr/mentions-legales-samp

*Dernière mise à jour : à compléter à la publication.*

---

## Notes de vérification (à ne pas publier)

| Affirmation | Vérification |
| --- | --- |
| Seule connexion : le fichier des actualités | Manifeste fusionné limité à la permission `INTERNET`, trafic en clair interdit ; code réseau confiné à `data/NewsClient.kt` (contrôlé à chaque exécution de l'intégration continue, ADR 0008) |
| Ce qui part de l'appareil | `HttpNewsFetcher` : `GET` sans paramètre, en-têtes `Accept`, `User-Agent`, `If-None-Match`/`If-Modified-Since` seulement, aucun cookie ; vérifié par `HttpNewsFetcherTest` |
| Au plus une fois par jour, application ouverte | `NewsRepository` (24 heures après une lecture réussie, une heure après un échec), appelé au passage au premier plan ; `NewsRepositoryTest` |
| Durée de conservation des journaux | **À obtenir du projet du site** (demande « actualités », point 5) |
| Aucune mesure d'audience, publicité ni rapport d'incident | Dépendances de `app/build.gradle.kts` : uniquement AndroidX (activity, Compose, lifecycle) |
| Données enregistrées | `ReaderPreferences` (position, mode, réglages, ambiance), `BookmarkStore` (signets) et `SharedPreferencesNewsStateStore` (actualités reçues et vues), dans les `SharedPreferences` |
| Sauvegarde limitée à ces données | `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml` (ADR 0005) ; cache des actualités exclu |
| Licence du corpus | `docs/corpus/WIKISOURCE.md`, écran Crédits |

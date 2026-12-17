# Complément à la demande « Politique de confidentialité » de l'application Lire Proust : texte version 2

Bonjour. Cette demande vient du projet de l'application Android « Lire Proust »
(identifiant `fr.lireproust.app`), éditée par la SAMP. Elle complète la demande déjà transmise
le 2 décembre 2026 pour créer la page « Politique de confidentialité — application Lire Proust »
à l'adresse https://www.amisdeproust.fr/ressources/oeuvres-de-proust/application/confidentialite.
Elle se suffit à elle-même.

## Pourquoi ce complément

L'application affichera les actualités de la SAMP, lues dans un fichier public du site (demande
séparée « flux des actualités pour l'application Lire Proust »). Le propriétaire a décidé que
l'application et ce fichier sortiraient ensemble. Le texte de la politique doit donc décrire
cette connexion dès sa première publication.

## Ce qu'il faut faire

1. **Remplacer** le texte de la page par celui ci-dessous (version 2), sans modification de
   fond. Le reste de la demande initiale ne change pas : adresse, emplacement, page publique et
   indexable, recette locale puis distante, production avec l'accord explicite d'Éric.
2. **Compléter** « [durée à confirmer par le projet du site] » avec la durée réelle de
   conservation des journaux du serveur (accès HTTP, adresse IP, `User-Agent`), relevée dans la
   configuration du serveur (Plesk, journaux et rotation). Indiquer en retour la source de cette
   durée. Si la durée n'est pas déterminable, le signaler plutôt que d'écrire une valeur
   supposée.
3. Si la version 1 est déjà en recette, la remplacer ; si elle est déjà en production, la
   remplacer aussi, avec l'accord d'Éric, et mettre à jour la ligne « Dernière mise à jour ».
4. **Vérifications** en recette distante puis en production : statut HTTP 200, type
   `text/html`, page affichée sans connexion, présence des textes « ne suit pas votre lecture »
   et « Actualités de la SAMP », aucune occurrence de « [durée à confirmer », lien vers les
   mentions légales fonctionnel, pas de `noindex`.
5. Compte rendu : adresse finale, durée de conservation retenue et sa source, sorties des
   vérifications.

## Texte de la page (version 2)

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

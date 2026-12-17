# Demande au projet du site : page « Politique de confidentialité » de l'application Lire Proust

Bonjour. Cette demande vient du projet de l'application Android « Lire Proust »
(identifiant `fr.lireproust.app`), application de lecture d'*À la recherche du temps perdu*
éditée par la SAMP. Elle se suffit à elle-même : tout ce qu'il faut est ci-dessous.

## Ce qu'il faut faire

1. Créer, sur le site public, une page **« Politique de confidentialité — application Lire
   Proust »** à l'adresse :
   **https://www.amisdeproust.fr/ressources/oeuvres-de-proust/application/confidentialite**
   - Elle prend place à côté des pages du lecteur (`/ressources/oeuvres-de-proust/lire`,
     `/ressources/oeuvres-de-proust/note-sur-le-texte`), selon les conventions du site
     (gabarit, arbre, menus, langues) et ses modes opératoires habituels.
   - L'adresse `/ressources/oeuvres-de-proust/application` est réservée pour une future page
     de présentation de l'application ; ne pas la créer maintenant, sauf si la structure du
     site l'impose (dans ce cas, page minimale renvoyant à la politique).
2. **Contenu** : le texte ci-dessous, en français, **sans modification de fond**. Il décrit le
   comportement réel de l'application, vérifié dans son code ; toute reformulation qui en
   change le sens doit être soumise au projet de l'application. Une mise en forme et des
   traductions dans les autres langues du site sont possibles selon vos conventions ; la
   version française fait foi.
3. Compléter la ligne « Dernière mise à jour » par la date de mise en ligne.
4. La page doit être **publique et indexable** en production : Google Play exige une adresse
   accessible sans connexion, et ses vérificateurs la consultent.
5. Déroulement habituel : environnement de recette local, puis environnement de recette
   distant pour validation par Éric, puis environnement de production distant **avec son
   accord explicite**.
6. Vérifications attendues en production : statut HTTP 200, type `text/html`, page affichée
   sans connexion, présence du texte « ne collecte, ne transmet et ne vend aucune donnée
   personnelle », lien vers les mentions légales fonctionnel, pas de `noindex`.
7. Communiquer en retour l'adresse finale (si elle diffère) : elle sera saisie dans la Play
   Console et dans la fiche Google Play.

## Observation annexe (facultative)

Le domaine **lireproust.fr** renvoie toute adresse vers le lecteur en ajoutant le chemin
demandé après le fragment. Exemple constaté le 2 décembre 2026 avec `curl` :
`https://www.lireproust.fr/confidentialite` → 301 vers
`https://www.amisdeproust.fr/ressources/oeuvres-de-proust/lire#tome=1&section=t1-s001confidentialite`.
Si vous jugez utile de corriger cette redirection (par exemple : chemin vide → lecteur ;
autres chemins conservés ou ignorés proprement), merci de le signaler ; ce n'est pas un
préalable à la page demandée.

## Texte de la page

**Lire Proust** est une application de lecture d'*À la recherche du temps perdu* de Marcel
Proust, éditée par la Société des Amis de Marcel Proust et des Amis de Combray (SAMP),
association reconnue d'utilité publique, 4 rue du Docteur Proust, 28120 Illiers-Combray.

## En bref

L'application ne collecte, ne transmet et ne vend aucune donnée personnelle. Elle fonctionne
entièrement sans connexion, sans compte et sans publicité.

## Ce que l'application enregistre, et où

Pour que vous retrouviez votre lecture, l'application enregistre **sur votre appareil
seulement** :

- votre dernière position de lecture (volume et passage) et le mode de lecture choisi ;
- vos réglages d'affichage (taille du texte, interligne, marges, ambiance Ivoire, Sépia ou Nuit) ;
- vos signets (passage marqué, premiers mots, date).

Ces informations ne quittent jamais l'appareil du fait de l'application : celle-ci ne demande
aucun accès à Internet et ne contient aucun outil de mesure d'audience, de publicité ou de
rapport d'incident. La SAMP n'y a pas accès.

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

L'application ne collecte aucune donnée, y compris auprès des enfants.

## Le texte et ses sources

Le texte de Proust est dans le domaine public. La transcription utilisée provient de Wikisource
(édition Gallimard de 1946), sous licence Creative Commons Attribution – Partage dans les mêmes
conditions (CC BY-SA). Les sources, révisions et licences sont indiquées dans l'écran
« Crédits » de l'application.

## Modifications

Si le fonctionnement de l'application change d'une manière qui touche vos données (par exemple
l'ajout d'actualités nécessitant une connexion), cette page sera mise à jour avant la diffusion
de la version concernée, avec la date de mise à jour.

## Contact

Société des Amis de Marcel Proust et des Amis de Combray — contact@amisdeproust.fr.
Mentions légales : https://www.amisdeproust.fr/mentions-legales-samp

*Dernière mise à jour : à compléter à la publication.*

# Fiche Google Play de « Lire Proust » — projet

*À valider par le propriétaire avant saisie dans la Play Console. Limites de Google : titre
30 caractères, description courte 80, description complète 4 000
([éléments de la fiche](https://support.google.com/googleplay/android-developer/answer/9859152)).
Chaque affirmation correspond à une fonction présente au commit indiqué dans le journal Git.*

## Titre (11 caractères)

Lire Proust

## Description courte (73 caractères)

À la recherche du temps perdu, en entier, hors ligne, sans compte ni pub.

## Description complète

Lire Proust réunit les sept volumes d’À la recherche du temps perdu de Marcel Proust, du
premier mot de Du côté de chez Swann au dernier du Temps retrouvé, dans une application pensée
pour la lecture longue.

L’application est proposée gratuitement par la Société des Amis de Marcel Proust et des Amis
de Combray, association reconnue d’utilité publique, qui anime aussi le site lireproust.fr.

UNE LECTURE CONFORTABLE
• Lecture par pages ou en continu, au choix, sans perdre votre place en passant de l’une à l’autre.
• Fonte Literata, conçue pour la lecture sur écran, avec césure et justification.
• Taille du texte, interligne et marges réglables, et des profils prêts à l’emploi.
• Trois ambiances, Ivoire, Sépia et Nuit, ou celle du système.
• Utilisable aux grandes tailles de caractères d’Android.

TOUTE LA RECHERCHE À PORTÉE DE MAIN
• Sommaire de chaque volume, avec filtre et navigation de section en section.
• Recherche dans l’œuvre entière, insensible aux accents : chaque résultat ouvre la page où
  se trouve le mot, surligné.
• Signets pour marquer les pages à retrouver.
• « Au hasard » : ouvrez une section prise au hasard, puis revenez d’un geste à votre lecture.
• Les actualités de la Société des Amis de Marcel Proust, directement dans l’application.
• Votre position est retrouvée à chaque ouverture, même après une rotation de l’écran ou un
  changement de réglage.

LIBRE, PRIVÉE, HORS LIGNE
• Le texte intégral est inclus : la lecture ne demande aucune connexion.
• Aucun compte, aucune publicité, aucun suivi de votre lecture. Vos signets et votre position
  restent sur votre téléphone.

LE TEXTE ET SES SOURCES
Le texte suit l’édition Gallimard de 1946, d’après la transcription de Wikisource, sous
licence Creative Commons BY-SA. L’écran « Crédits » indique les sources, les révisions
utilisées et les licences.

## Catégorie et coordonnées

- Catégorie : Livres et références.
- Adresse électronique : contact@amisdeproust.fr ; site : https://www.lireproust.fr.
- Politique de confidentialité : https://www.amisdeproust.fr/ressources/oeuvres-de-proust/application/confidentialite (proposée le 2 décembre 2026, à créer dans le projet du site ; voir `politique-de-confidentialite.md`).

## Réponses préparées pour le formulaire « Sécurité des données »

([aide Google](https://support.google.com/googleplay/android-developer/answer/10787469))

| Question | Réponse | Justification |
| --- | --- | --- |
| L’application collecte-t-elle ou partage-t-elle des données utilisateur des types requis ? | **Non** (à revérifier sur le formulaire) | Position, réglages et signets restent sur l’appareil : selon l’aide de Google, un traitement uniquement local n’est pas une collecte. La seule requête réseau (fichier public des actualités, ADR 0008) ne transmet aucun type de donnée de la liste de Google : ni identifiant d’appareil, ni contenu, ni activité. L’adresse IP n’y est pas une catégorie en soi ; elle ne se déclare, comme « position approximative », que si elle sert à situer l’appareil, ce qui n’est pas le cas |
| Les données sont-elles chiffrées en transit ? | Sans objet | Aucune donnée utilisateur transmise ; la requête des actualités est de toute façon en HTTPS, le trafic en clair étant interdit dans le manifeste |
| Les utilisateurs peuvent-ils demander la suppression de leurs données ? | Sans objet (pas de collecte) | Suppression possible sur l’appareil : retrait des signets, désinstallation |

## Autres déclarations de la Console (à faire par le propriétaire)

- **Publicités** : l’application ne contient pas de publicité.
- **Accès à l’application** : aucune restriction, aucun identifiant nécessaire.
- **Public cible** : **13 ans et plus** (décision du propriétaire, 2 décembre 2026) ; l’œuvre
  comporte des passages pour adultes et l’application ne vise pas les enfants.
- **Classification du contenu** : questionnaire IARC à remplir ; œuvre littéraire, sans
  violence graphique ni contenu interactif entre utilisateurs.
- **Statut de professionnel (DSA)** : déjà déclaré pour le compte (professionnel).

## Éléments graphiques à produire

- Icône 512 × 512, PNG 32 bits : à partir de l’icône retenue par le propriétaire.
- Bannière 1 024 × 500, JPEG ou PNG 24 bits sans transparence.
- Captures de téléphone (au moins 2) : lecture en Ivoire, Sépia et Nuit, sommaire,
  recherche avec occurrence surlignée, signets. Les captures `ambiance-*` et
  `recherche-occurrence-surlignee` de l’intégration continue servent de premières versions ;
  les définitives seront prises sur le Galaxy S23 Ultra.

# ADR 0006 — Signets locaux

Date : 26 novembre 2026. Statut : adopté (révisable par le propriétaire).

## Contexte

Le MVP exige des signets hors ligne (critère 6 du jalon « Android stabilisé »). Sur
lireproust.fr, un signet marque une section entière ; il est enregistré dans le navigateur
et peut être synchronisé avec l'espace adhérent par l'API `/ressources/oeuvres-de-proust/reperes`
(format `items` : `client_id`, `kind`, `payload`, `updated_at`). Aucune synchronisation n'est
prévue dans le MVP (ADR 0001), et l'API actuelle n'accepte qu'une session de navigateur.

## Décision

- Un signet marque **la page lue**, pas la section : il est posé à l'ancrage de la page
  (premier caractère, `TextAnchor`) et rouvre exactement cette page, quels que soient les
  réglages typographiques (la pagination coupe toujours une page à l'ancrage restauré). En
  lecture continue, il marque le passage affiché en haut de l'écran.
- Le ruban de la barre supérieure pose ou retire le signet de la page affichée. Une page est
  « marquée » si un signet tombe entre son premier caractère et celui de la page suivante.
  La liste « Signets », ouverte depuis le sommaire, est triée dans l'ordre de lecture ;
  chaque signet s'ouvre ou se retire.
- Stockage : un fichier `SharedPreferences` distinct (`reader_bookmarks`), séparé du corpus,
  contenant le tableau `items` au format du site. Le `payload` reprend les champs d'un signet
  du site (`section`, `volume`, `paragraph`, `displayNumber`, `heading`, `volumeTitle`,
  `incipit`, `savedAt`, `updatedAt`) et ajoute l'ancrage exact (`anchor`). Les suppressions
  sont conservées (`deleted`, 1 000 au plus), comme sur le site, pour qu'une fusion future
  soit possible. `client_id` respecte la contrainte de l'API (`^[A-Za-z0-9._:-]+$`,
  64 caractères au plus).
- Les signets suivent la politique de sauvegarde de l'ADR 0005 (domaine `sharedpref`) : ils
  accompagnent les réglages et la position lors d'un changement de téléphone, et rien d'autre.

## Points à vérifier avant toute synchronisation

- Le site identifie un signet par sa section (`client_id` = identifiant de section) ;
  l'application en autorise plusieurs par section. La correspondance (un signet de section
  par section marquée, par exemple) reste à décider avec le site.
- La signification exacte des champs `volume` (ici : numéro du tome, 1 à 7) et `heading`
  (ici : partie ou chapitre du sommaire qui précède la page) n'a pas été vérifiée dans le
  code du site ; elle doit l'être avant la première synchronisation.

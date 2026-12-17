# ADR 0007 — Nom et identifiant de l'application

Date : 28 novembre 2026. Statut : adopté par le propriétaire.

## Décision

- **Nom affiché** (lanceur, Google Play, écran Crédits) : **Lire Proust**, comme le site
  lireproust.fr dont l'application reprend les fonctions.
- **Identifiant d'application** (`applicationId`) : **`fr.lireproust.app`**, formé sur le
  domaine lireproust.fr écrit à l'envers. Il remplace `fr.samp.proustreader`.
- L'espace de noms du code (`namespace`, paquetages Kotlin `fr.samp.proustreader…`) reste
  inchangé : il n'est visible ni des utilisateurs ni de Google Play, et le renommer n'apporterait
  qu'un risque de régression.

## Conséquences

- L'identifiant devient définitif au premier envoi d'un paquet sur Google Play : Google tient un
  identifiant différent pour une autre application.
- Le même identifiant est prévu pour la version iPhone et iPad (bundle ID), et pour l'association
  des liens lireproust.fr à l'application (fichier `/.well-known/assetlinks.json` sur le site).
- Une application déjà installée sous l'ancien identifiant (versions de développement) ne reçoit
  pas la nouvelle comme mise à jour : elle cohabite et peut être désinstallée.

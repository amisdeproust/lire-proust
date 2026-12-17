# Demande au projet du site : flux des actualités pour l'application Lire Proust

Bonjour. Cette demande vient du projet de l'application Android « Lire Proust »
(identifiant `fr.lireproust.app`), application de lecture d'*À la recherche du temps perdu*
éditée par la SAMP. Elle se suffit à elle-même : tout ce qu'il faut est ci-dessous.

## Objectif

La SAMP veut publier des actualités qui s'affichent dans l'application. Elles seront rédigées
dans l'outil d'administration du site, puis lues par l'application dans un fichier JSON public.
L'application ne fait qu'une requête `GET` par jour au plus, sans cookie ni identifiant.

Le site a déjà une rubrique « Actualités » (`https://www.amisdeproust.fr/actualites`), sans
flux RSS, Atom ou JSON annoncé dans la page d'accueil (constat du 2 décembre 2026).

## Ce qu'il faut faire

1. **Choisir les actualités à publier dans l'application** : soit une case « Afficher dans
   l'application Lire Proust » sur les actualités existantes, soit une collection dédiée.
   Choix laissé au projet du site, selon ses conventions ; merci d'indiquer lequel est retenu
   et comment Éric s'en sert. Chaque actualité publiée dans l'application doit permettre de
   saisir : un titre, un résumé en texte brut (400 caractères au plus), un lien facultatif,
   une importance (`normal` ou `important`), une date de fin d'affichage facultative.
2. **Exposer le fichier** à l'adresse :
   **https://www.amisdeproust.fr/api/lire-proust/actualites.json**
   - Si cette adresse ne convient pas à l'architecture du site, en proposer une autre sur
     `www.amisdeproust.fr` ; elle sera inscrite dans l'application et ne devra plus changer.
3. **Format** (version 1) :

```json
{
  "schema_version": 1,
  "generated_at": "2026-12-02T16:00:00Z",
  "items": [
    {
      "id": "2026-12-bmp-76",
      "published_at": "2026-12-02T09:00:00Z",
      "expires_at": null,
      "importance": "normal",
      "title": "Le Bulletin Marcel Proust n° 76 est paru",
      "summary": "Texte brut, 400 caractères au plus.",
      "url": "https://www.amisdeproust.fr/actualites/..."
    }
  ]
}
```

   - `id` : stable dans le temps (jamais réattribué), conforme à `^[A-Za-z0-9._:-]{1,64}$`.
     L'application s'en sert pour mémoriser ce que le lecteur a déjà vu.
   - Dates en UTC, format ISO 8601 avec `Z`.
   - `expires_at` et `url` peuvent valoir `null`. `url` commence par
     `https://www.amisdeproust.fr/`.
   - `title` et `summary` en texte brut : ni HTML, ni Markdown, entités décodées ;
     espaces insécables conservées.
   - 20 éléments au plus, du plus récent au plus ancien ; seulement les actualités publiées
     (pas les brouillons) et non expirées.
   - Liste vide si rien n'est à afficher : `"items": []`, toujours avec le statut 200.
4. **En-têtes HTTP attendus**
   - `Content-Type: application/json; charset=utf-8`.
   - **Aucun `Set-Cookie`** : la route ne doit passer ni par la session, ni par le CSRF, ni
     par Matomo.
   - `ETag` ou `Last-Modified`, avec réponse `304` aux requêtes conditionnelles.
   - `Cache-Control: public, max-age=3600`.
   - Servi directement en 200, sans redirection, en HTTPS.
5. **Journaux du serveur** : indiquer si les requêtes vers cette adresse sont journalisées
   (adresse IP, `User-Agent`) et pendant combien de temps les journaux sont conservés. La
   politique de confidentialité de l'application devra le dire.
6. **Déroulement habituel** : recette locale, puis recette distante pour validation par Éric,
   puis production **avec son accord explicite**. Fournir l'adresse de recette distante du
   fichier : l'application sera essayée dessus avant la production.
7. **Vérifications attendues** (recette distante puis production) :
   - `curl -sI <adresse>` : statut 200, type JSON, aucun `Set-Cookie`, `ETag` ou
     `Last-Modified` présent ;
   - même requête avec `If-None-Match` (ou `If-Modified-Since`) : statut 304 ;
   - le JSON est valide (`python -m json.tool`) et suit le format ci-dessus ;
   - une actualité de test créée dans l'administration apparaît dans le fichier, puis
     disparaît quand elle est dépubliée ou expirée.

## Compte rendu attendu

L'adresse définitive, le mode de saisie retenu (case ou collection), la réponse sur les
journaux, les sorties des vérifications du point 7, et tout écart par rapport à cette demande
avec sa raison.

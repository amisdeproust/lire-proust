# ADR 0008 — Actualités de la SAMP dans l'application

Date : 2 décembre 2026. Statut : **adopté par le propriétaire** le 2 décembre 2026
(voir « Décisions du propriétaire »). Implémenté ; le fichier du site reste à créer.

## Contexte

Le propriétaire souhaite pouvoir publier des actualités qui s'affichent à l'intérieur de
l'application. L'application ne déclare aujourd'hui aucune permission `INTERNET`
(ADR 0005), et la politique de confidentialité en cours de publication l'affirme.
Elle annonce aussi que l'ajout d'actualités nécessitant une connexion entraînera sa mise à
jour avant la diffusion de la version concernée.

Le site www.amisdeproust.fr a déjà une rubrique « Actualités »
(`https://www.amisdeproust.fr/actualites`), mais aucun flux RSS, Atom ou JSON n'y est annoncé
(page d'accueil consultée le 2 décembre 2026).

## Décision proposée

1. **Source unique : le site de la SAMP.** Les actualités destinées à l'application sont
   rédigées dans l'outil d'administration du site (une case « afficher dans Lire Proust » ou
   une collection dédiée, au choix du projet du site). Le site les expose dans un fichier JSON
   public, statique du point de vue de l'application :
   `https://www.amisdeproust.fr/api/lire-proust/actualites.json` (format ci-dessous).
   Aucune actualité n'est écrite dans le code de l'application.
2. **Lecture seule, sans identifiant.** L'application fait une simple requête `GET` HTTPS,
   sans cookie, sans identifiant d'appareil ni d'utilisateur, sans rien transmettre de la
   lecture (ni tome, ni position, ni recherche). L'en-tête `User-Agent` indique seulement
   « LireProust/<version> (Android) ».
3. **Sobriété.** Après une lecture réussie, pas de nouvelle requête avant 24 heures ; après un
   échec, nouvel essai au plus tôt une heure plus tard. La requête n'est faite que lorsque
   l'application passe au premier plan : aucune tâche de fond, aucune notification poussée
   (qui exigerait Firebase et un identifiant d'appareil). Requête conditionnelle
   (`If-None-Match` / `If-Modified-Since`), délai maximal de 10 secondes, fichier de 256 Kio
   au plus, redirections non suivies, échec silencieux : la lecture n'en dépend jamais.
4. **Affichage discret.**
   - Une entrée « Actualités de la SAMP » dans le panneau de navigation, avec le nombre
     d'actualités non lues.
   - À l'ouverture, un bandeau refermable au-dessus du texte, seulement pour une actualité
     marquée `important` et pas encore vue. Jamais d'affichage au milieu d'une page de texte.
   - Le texte est affiché en texte brut ; le lien « Lire la suite » ouvre le navigateur.
5. **Toujours actives.** Les actualités sont une fonction essentielle de l'application : aucun
   réglage ne les désactive (décision du propriétaire). Sans réseau, l'application affiche les
   dernières actualités reçues.
6. **Contrôles.** L'intégration continue vérifie que la seule permission réseau est
   `INTERNET`, que le trafic en clair est interdit, et qu'une seule classe du code ouvre
   une connexion.

## Format du fichier (version 1)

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

- `id` : stable, `^[A-Za-z0-9._:-]{1,64}$` ; sert à mémoriser les actualités lues.
- `importance` : `normal` ou `important`.
- `expires_at` : facultatif ; passé cette date, l'application ne montre plus l'actualité.
- `url` : facultative, en `https://www.amisdeproust.fr/` uniquement (les autres sont ignorées).
- 20 éléments au plus, du plus récent au plus ancien. Champs inconnus ignorés ; une
  `schema_version` supérieure à celle que l'application connaît est ignorée sans erreur.

## Conséquences

- **Permission `INTERNET`** dans le manifeste ; l'ADR 0005 est modifié sur ce point.
- **Politique de confidentialité** : à mettre à jour avant la diffusion de la version qui
  contient les actualités. Elle devra dire ce qui part de l'appareil (adresse IP et en-tête
  `User-Agent`, inévitables pour toute requête), ce qui n'en part pas (lecture, réglages,
  signets), la durée de conservation des journaux du serveur du site, et comment désactiver
  la fonction.
- **Fiche Google Play, section « Sécurité des données »** : l'application ne transmet aucune
  donnée utilisateur des types listés par Google. L'adresse IP n'est reçue que par le
  serveur, comme pour toute page web. Selon l'aide de Google, des données transmises puis
  traitées de façon éphémère n'apparaissent pas dans la section publiée. La réponse
  « aucune collecte » reste donc l'hypothèse retenue, à vérifier sur le formulaire au moment
  de la soumission.
- **iPhone** : le même fichier servira à la future version iOS.

## Décisions du propriétaire (2 décembre 2026)

1. **Fonction essentielle, non désactivable.**
2. **Calendrier synchronisé** : l'application et le fichier du site sortent ensemble. La
   première version diffusée sur Google Play contient les actualités, et ne part pas tant que
   le fichier n'est pas en production.

## Implémentation

| Élément | Emplacement |
|---|---|
| Lecture et validation du fichier | `data/News.kt` (`NewsFeed.parse`) |
| Seule connexion réseau du code | `data/NewsClient.kt` (`HttpNewsFetcher`) |
| Cache, délais, actualités vues | `data/NewsRepository.kt`, fichier `reader_news` exclu de la sauvegarde |
| Écran, bandeau, entrée du sommaire | `ui/NewsScreen.kt`, `ui/ProustApp.kt` |
| Adresse du fichier | `BuildConfig.NEWS_FEED_URL` ; autre adresse en HTTPS avec `-PnewsFeedUrl=…` (recette du site) |
| Tests | `NewsFeedTest`, `NewsRepositoryTest`, `HttpNewsFetcherTest` (serveur local), `NewsInstrumentedTest` (faux fichier) ; les autres tests instrumentés coupent le réseau (`LireProustTestRunner`) |
| Contrôle continu | une seule permission (`INTERNET`), trafic en clair interdit, code réseau confiné à `NewsClient.kt` |

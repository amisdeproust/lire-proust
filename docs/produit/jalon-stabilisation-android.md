# Jalon « Android stabilisé » — condition pour écrire à Jérôme Bastianelli

Décision d'Éric (25/11/2026) : la réponse à Jérôme (gratuité, recrutement de testeurs
adhérents Android et Apple, actualités et notifications) attend que l'application Android
soit stabilisée. Ce document fixe ce que « stabilisée » veut dire, pour que le moment soit
constaté et non estimé. Chaque critère se vérifie sur la branche de travail poussée sur
GitHub (`amisdeproust/proust-reader`).

| # | Critère | Preuve attendue | État au 26/11/2026 (12 h) |
| --- | --- | --- | --- |
| 1 | Intégration continue verte : compilation, tests unitaires, lint, tests instrumentés | trois exécutions GitHub Actions consécutives réussies | ✅ 3/3 depuis la correction des annulations : exécutions 45793679540, 45797230030 et 45800732710, chacune 40/40 sur émulateur (API 36, profil Pixel 7 Pro) et 35 tests unitaires. Les échecs intermittents antérieurs avaient une cause réelle, trouvée grâce aux captures d'échec (`FailureCapture`) : voir ci-dessous |
| 2 | Les sept volumes se lisent du début à la fin, sans passage inaccessible | test instrumenté parcourant la dernière page de chaque volume | ✅ `ReadingContinuityInstrumentedTest`, 7/7 ; douze pages consécutives se suivent sans manque ni répétition à travers les fenêtres de chargement |
| 3 | Modes continu et paginé ; bascule et rotation sans perte de position | tests instrumentés de bascule et de rotation | ✅ `ModeSwitchInstrumentedTest` (pages → continu → pages au milieu d'un long paragraphe : même page) ; `RotationInstrumentedTest` (portrait → paysage → portrait : même première phrase, même page) ; changement de profil typographique : même première phrase (`SettingsRestartInstrumentedTest`) |
| 4 | Dernière position et réglages restaurés après redémarrage | test instrumenté avec recréation de l'activité | ✅ `ReaderRestartInstrumentedTest` (même page) ; `SettingsRestartInstrumentedTest` (profil « Accessible », 22 pt, conservé avec la page) |
| 5 | Recherche sûre (accents, apostrophes, ponctuation) ouvrant l'occurrence exacte | tests unitaires de normalisation et test instrumenté d'ouverture | ✅ requête FTS4 construite mot par mot (`SearchQuery`, 7 tests unitaires) ; ponctuation, guillemets et mots `OR`/`NEAR` testés sur le corpus réel ; occurrence repérée sans tenir compte des accents ni de la forme de l'apostrophe ; la page s'ouvre sur l'occurrence, barre masquée. Le surlignage reste à faire (parité avec le site) |
| 6 | Signets hors ligne | test instrumenté créer / retrouver / supprimer | ✅ ADR 0006 ; `BookmarksInstrumentedTest` (signet posé, conservé après recréation, page rouverte à l'identique, retiré) et `BookmarkStoreInstrumentedTest` |
| 7 | Sources et licences visibles (corpus, révisions, fonte) | écran Crédits et test existant | ✅ |
| 8 | Aucun accès réseau ni compte requis ; politique de sauvegarde Android décidée | manifeste vérifié | ✅ ADR 0005. **Mise à jour du 2/12/2026** : la lecture ne demande toujours aucun réseau ni compte ; la seule connexion sert aux actualités de la SAMP (ADR 0008), sans identifiant ni donnée de lecture. Le contrôle automatique vérifie désormais : permission `INTERNET` seule, trafic en clair interdit, code réseau confiné à `NewsClient.kt` (exécution 46947923176) |
| 9 | Grandes tailles de texte utilisables | captures à 200 % d'échelle de police | ✅ `LargeFontInstrumentedTest` : lecture, page suivante, sommaire (commandes qui défilent avec la liste, boutons de section empilés), recherche et ouverture de l'occurrence, captures `grand-texte-01` à `07`. Limite : le panneau des réglages, fenêtre distincte, n'est pas simulé à 200 % par le test ; à vérifier sur le S23 Ultra |
| 10 | Version installable par des testeurs | APK ou AAB de test signé par une clé de test, test interne Google Play prêt | ❌ attend la console Play et l'accord d'Éric sur la signature |

Défauts trouvés et corrigés par ces tests le 26/11 : la dernière page d'une fenêtre de
chargement était tronquée (une page n'était donc pas toujours la même pour un même ancrage) ;
la dernière demande de page était rejouée après une bascule de mode ou un changement de
fenêtre, ce qui sautait une page ; la lecture continue ne retenait que le début du paragraphe ;
la barre supérieure couvrait l'occurrence après une recherche ; un chargement annulé (remplacé par un autre, au démarrage ou lors d'une navigation rapide) affichait l'écran d'erreur « The coroutine scope left the composition » ; la requête de recherche
pouvait être invalide (tiret ou guillemet isolés) ; aux grandes tailles de texte, les commandes
du sommaire pouvaient masquer la liste des sections.

Quand les critères 1 à 9 sont satisfaits et que le critère 10 ne dépend plus que d'une action
d'Éric, l'application est réputée stabilisée : on prépare alors le brouillon pour Jérôme dans
Thunderbird.

**Constat du 26/11/2026, 12 h** : les critères 1 à 9 sont satisfaits ; le critère 10 ne dépend
plus que d'Éric (console Google Play, clé de signature de test). Réserve : le rendu à 200 % du
panneau des réglages et l'ensemble du parcours restent à vérifier sur le Galaxy S23 Ultra.

## Point du 2 décembre 2026 (soir)

- Exécution 46947923176 (commit `ab3b199`, actualités comprises) : verte, 44/44 tests sur
  émulateur, 59 tests unitaires, lint, contrôle du manifeste, essai de la version publiée (R8).
- Les deux exécutions précédentes ont échoué pour des causes propres à l'émulateur, corrigées :
  bulle système « plein écran » dans l'essai de la version publiée (46935178539), capture
  d'écran non rendue à temps (46940653908). La série de trois exécutions vertes consécutives du
  critère 1 est donc à reconstituer après ces corrections.
- Critère 10 : APK d'essai signé remis à Éric ; clé d'envoi créée ; l'envoi en test interne sur
  Google Play attend le feu vert d'Éric après ses essais et la sortie conjointe du fichier des
  actualités du site.

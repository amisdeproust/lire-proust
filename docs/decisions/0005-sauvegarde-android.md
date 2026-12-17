# ADR 0005 — Sauvegarde Android et absence de réseau

Date : 25 novembre 2026. Statut : adopté (révisable par le propriétaire).

## Contexte

Le cahier des charges promet une application « locale et privée » et demande de décider
explicitement de la politique Android Backup. Le prototype déclarait `allowBackup="true"`
sans règle : la sauvegarde Google aurait emporté la base du corpus (environ 16 Mo), inutile
puisqu'elle est dans l'APK, avec les réglages et la position de lecture.

## Décision

- La sauvegarde reste autorisée, mais limitée aux `SharedPreferences` : réglages
  typographiques, mode de lecture et dernière position. Changer de téléphone permet ainsi
  de retrouver sa lecture. Le corpus et tout autre fichier sont exclus
  (`res/xml/backup_rules.xml` jusqu'à Android 11, `res/xml/data_extraction_rules.xml`
  ensuite).
- Ces données ne transitent que par le compte Google de l'utilisateur, selon ses propres
  réglages de sauvegarde. La SAMP n'y a pas accès et l'application n'envoie rien.
- L'application ne déclare aucune permission `INTERNET`. Le module
  `ui-text-google-fonts`, qui servait à télécharger des fontes, est retiré : Literata est
  embarquée. L'intégration continue vérifie que le manifeste fusionné ne contient aucune
  permission réseau.

## Conséquences

Les signets sont stockés dans les `SharedPreferences` (fichier `reader_bookmarks`, ADR 0006)
et suivent donc cette politique. Les notes à venir iront dans les `SharedPreferences` ou dans
une base distincte du corpus ; dans ce second cas, il faudra l'ajouter explicitement aux règles
de sauvegarde.

## Mise à jour du 2 décembre 2026 (ADR 0008)

L'application déclare désormais la permission `INTERNET`, pour la seule lecture du fichier public
des actualités de la SAMP. Le cache des actualités (`reader_news`) est exclu de la sauvegarde
Android : il est relu depuis le site. Les autres règles de cet ADR sont inchangées.

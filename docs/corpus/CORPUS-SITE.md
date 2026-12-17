# Corpus repris de lireproust.fr

Depuis le 23 novembre 2026, la base embarquée `app/src/main/assets/databases/proust-corpus.db` est construite à partir du corpus du lecteur web de la SAMP (lireproust.fr). Les spécifications du site sont décrites dans `docs/produit/reponses-site-donnees-corpus-2026-11-23.md`.

L'ancienne chaîne, qui extrayait les pages Wikisource « Texte entier » (`import_wikisource.py`, `build_sqlite.py`), reste dans `tools/corpus/` pour mémoire. Elle n'alimente plus l'application.

## Commande

```
python tools/corpus/import_site_corpus.py --site <racine du site>/recette/httpdocs \
    --out app/src/main/assets/databases/proust-corpus.db \
    --report docs/corpus/site-corpus-report.json
```

- Dépendance : Python 3.12 et PyYAML.
- Le script ne lit que les fichiers du site ; il n'accède pas au réseau et ne modifie rien sur le site.
- Pour les mêmes entrées, il produit une base identique octet pour octet. Deux exécutions successives ont donné la même empreinte SHA-256, `ef9d659b…`.

## Ce qui est repris tel quel

- **Sections et paragraphes** : 541 sections, 4 685 paragraphes, avec les identifiants du site (`t1-s001`, `t1-p0001`), stockés dans `section` et `passage.paragraph_id`.
- **Texte** : `display_text` contient le champ `text` du site, caractère pour caractère. Seule exception : l'espace qui remplace un `<br>` devient `\n`, pour conserver les vers. Les décalages restent donc ceux du site.
- **Italiques, exposants et petits caractères** : ils sont dans `spans_json`.
- **Provenance par tome** : révision Wikisource, date, licence déclarée, contributeurs et fac-similés. Elle est stockée dans `volume`, et l'écran « À propos » la lit à partir de la base.
- **Notice de provenance** : la version de recette est stockée dans `notice`.
- **Annotations** : 968 fiches, sélectionnées et ordonnées comme le fait le contrôleur du site. Elles sont stockées dans `annotation` et `annotation_target`, sans être encore affichées.
- **Version du corpus** : `corpus_meta.corpus_version` et le fichier `proust-corpus.version`. L'application réinstalle la base dès que cette version change ; un corpus plus ancien ne bloque plus la mise à jour.

## Écart volontaire : les titres de parties et de chapitres

Le site intercale l'intitulé de chaque section avant son premier paragraphe. Or son découpage automatique rattache à la section suivante tout reliquat de moins de 550 mots. L'intitulé d'une partie peut donc précéder de quelques paragraphes le vrai début de cette partie. Exemples relevés dans la base produite :

| Tome | Intitulé du site | Vrai début de la division |
|---|---|---|
| *Du côté de chez Swann* | « DEUXIÈME PARTIE UN AMOUR DE SWANN » avant `t1-p0359` | `t1-p0361` (« Pour faire partie du “petit noyau”… ») |
| *Albertine disparue* | « CHAPITRE III Séjour à Venise » avant `t6-p0168` | `t6-p0169` (« Ma mère m’avait emmené passer quelques semaines à Venise… ») |
| *Sodome et Gomorrhe* | « CHAPITRE TROISIÈME » avant `t4-p0338` | `t4-p0339` |

Le site expose aussi trois « parties » pour *À l'ombre des jeunes filles en fleurs* et *Le Côté de Guermantes*. Elles reproduisent les volumes matériels de l'édition numérisée (voir `WIKISOURCE.md`, Navigation éditoriale).

L'application insère donc ses propres titres : les divisions éditoriales vérifiées en août 2026, consignées dans `tools/corpus/editorial_structure.json`. Chacune est placée devant le paragraphe exact où commence la division. Le placement a été obtenu en recherchant, dans le corpus du site, le premier paragraphe de chaque division de l'ancien corpus.

Les ordinaux obtenus sont identiques à ceux de l'ancien corpus, à un près pour deux entrées. Ils sont contrôlés par `CorpusRepositoryInstrumentedTest`.

L'intitulé de section du site reste disponible dans `section.heading`, pour la navigation par numéro de section.

## Ajout éditorial

Le paragraphe `t6-p0224` remplace le texte de Wikisource par un passage transcrit du manuscrit. Le site l'affiche entre crochets, avec une note. L'application insère cette note comme bloc distinct (`block_type = 'editorial_note'`), placé juste avant le paragraphe. Le texte du paragraphe n'est pas touché ; la note n'est pas indexée pour la recherche.

## Licence de la transcription

L'application affiche, tome par tome, la licence déclarée par l'export Wikisource (CC BY-SA 3.0). Savoir s'il faut retenir 3.0 ou 4.0 est une question juridique que le propriétaire doit trancher : voir la réponse C11 du projet site.

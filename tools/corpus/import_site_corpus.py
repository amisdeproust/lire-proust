#!/usr/bin/env python3
"""Construit la base SQLite de l'application à partir du corpus de lireproust.fr.

Source : l'arbre de recette du site de la SAMP (``recette/httpdocs``), lu en
lecture seule. Le script reprend sans les recalculer les sections, paragraphes,
identifiants, provenance et annotations publiés par le site, afin qu'un
paragraphe désigne le même texte dans l'application et sur le site.

Entrées utilisées (chemins relatifs à la racine du site) :

- ``public/assets/proust/corpus/index.json`` et ``tome-N.json`` ;
- ``public/assets/proust/corpus/NOTICE.txt`` ;
- ``content/collections/annotations_proust/default/*.md`` (fiches Statamic),
  filtrées et triées comme le fait ``ProustAnnotationsController``.

Le HTML d'origine n'est pas recopié : son texte est dans ``display_text`` (un
``<br>`` y devient ``\n`` sans changer les décalages) et ses styles dans
``spans_json``. Les empreintes SHA-256 des fichiers sources sont consignées
dans ``corpus_meta.input_files``.

Les titres de parties et de chapitres ne sont pas ceux des sections du site :
le découpage automatique du site rattache parfois la fin d'une division à la
section suivante, si bien que son intitulé précède de quelques paragraphes le
vrai début de la division. L'application insère donc les divisions éditoriales
vérifiées de ``editorial_structure.json`` devant le paragraphe exact où elles
commencent ; l'intitulé de section du site reste disponible dans ``section``.

Sortie : une base SQLite compatible avec les requêtes actuelles de
``CorpusRepository`` (tables ``volume``, ``passage``, ``passage_fts``,
``corpus_meta``), enrichie des tables ``section``, ``annotation``,
``annotation_target`` et ``notice``. Un fichier ``.version`` voisin porte
l'identifiant de version qui déclenche la réinstallation sur l'appareil.

Usage :

    python tools/corpus/import_site_corpus.py --site <racine du site> \
        --out app/src/main/assets/databases/proust-corpus.db
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import sqlite3
import sys
import unicodedata
from html.parser import HTMLParser
from pathlib import Path

import yaml

WORK_ID = "recherche-du-temps-perdu"
SCHEMA_VERSION = 3
# Composition du corpus : le plus grand « restored » du site. L'application (CORPUS_LAYOUT, dans
# Stores.kt) s'en sert pour convertir la position et les signets enregistrés avec un corpus antérieur.
CORPUS_LAYOUT = 1
SITE_BASE_URL = "https://www.amisdeproust.fr"
STRUCTURE_PATH = Path(__file__).with_name("editorial_structure.json")
READER_PATH = "/ressources/oeuvres-de-proust/lire"

# Identifiants de volume déjà utilisés par l'application (préférences, tests).
VOLUME_IDS = {
    1: "swann",
    2: "jeunes-filles",
    3: "guermantes",
    4: "sodome-gomorrhe",
    5: "prisonniere",
    6: "albertine-disparue",
    7: "temps-retrouve",
}

PARAGRAPH_ID = re.compile(r"^t\d+-p\d{4}$|^[a-z0-9-]+-p\d{4}$")
PARAGRAPH_SPLIT = re.compile(r"[\s,;]+")
SPACE_RUN = re.compile(r"[ \t\r\n]+")
INLINE_STYLES = {"em": "italic", "strong": "bold", "sup": "superscript", "sub": "subscript", "small": "small"}

SCHEMA = """
PRAGMA page_size = 4096;
PRAGMA journal_mode = OFF;
PRAGMA synchronous = OFF;

CREATE TABLE corpus_meta (
    key TEXT PRIMARY KEY NOT NULL,
    value TEXT NOT NULL
);

CREATE TABLE volume (
    id TEXT PRIMARY KEY NOT NULL,
    position INTEGER NOT NULL UNIQUE,
    title TEXT NOT NULL,
    source_page TEXT NOT NULL,
    source_revision INTEGER NOT NULL,
    block_count INTEGER NOT NULL,
    character_count INTEGER NOT NULL,
    work_id TEXT NOT NULL,
    short_title TEXT NOT NULL,
    year INTEGER,
    slug TEXT NOT NULL,
    section_count INTEGER NOT NULL,
    paragraph_count INTEGER NOT NULL,
    word_count INTEGER NOT NULL,
    source_url TEXT NOT NULL,
    revision_timestamp TEXT NOT NULL,
    license TEXT NOT NULL,
    license_url TEXT NOT NULL,
    contributors_count INTEGER NOT NULL,
    source_json TEXT NOT NULL,
    scans_json TEXT NOT NULL
);

CREATE TABLE section (
    rowid INTEGER PRIMARY KEY,
    id TEXT NOT NULL,
    work_id TEXT NOT NULL,
    volume_id TEXT NOT NULL REFERENCES volume(id),
    number INTEGER NOT NULL,
    local_number INTEGER NOT NULL,
    display_number TEXT NOT NULL,
    heading TEXT NOT NULL,
    word_count INTEGER NOT NULL,
    first_ordinal INTEGER NOT NULL,
    last_ordinal INTEGER NOT NULL,
    incipit TEXT NOT NULL,
    UNIQUE(work_id, id)
);

CREATE INDEX section_volume_number ON section(volume_id, number);

CREATE TABLE passage (
    rowid INTEGER PRIMARY KEY,
    stable_id TEXT NOT NULL UNIQUE,
    volume_id TEXT NOT NULL REFERENCES volume(id),
    ordinal INTEGER NOT NULL,
    block_type TEXT NOT NULL,
    heading_level INTEGER,
    display_text TEXT NOT NULL,
    spans_json TEXT NOT NULL,
    context_sha256 TEXT NOT NULL,
    work_id TEXT NOT NULL,
    section_id TEXT NOT NULL,
    paragraph_id TEXT,
    source_pages_json TEXT NOT NULL,
    editorial_json TEXT,
    added_layout INTEGER NOT NULL DEFAULT 0,
    UNIQUE(volume_id, ordinal)
);

CREATE INDEX passage_volume_ordinal ON passage(volume_id, ordinal);
CREATE INDEX passage_paragraph ON passage(work_id, paragraph_id);

CREATE VIRTUAL TABLE passage_fts USING fts4(
    search_text,
    content="",
    tokenize=unicode61
);

CREATE TABLE annotation (
    rowid INTEGER PRIMARY KEY,
    id TEXT NOT NULL,
    work_id TEXT NOT NULL,
    kind TEXT NOT NULL,
    label TEXT NOT NULL,
    href TEXT NOT NULL,
    wikidata TEXT,
    wikipedia TEXT,
    location TEXT,
    image_json TEXT,
    priority INTEGER NOT NULL,
    UNIQUE(work_id, id)
);

CREATE TABLE annotation_target (
    annotation_rowid INTEGER NOT NULL REFERENCES annotation(rowid),
    position INTEGER NOT NULL,
    match TEXT NOT NULL,
    paragraphs_json TEXT NOT NULL,
    exclude_json TEXT NOT NULL,
    PRIMARY KEY(annotation_rowid, position)
);

CREATE TABLE notice (
    work_id TEXT PRIMARY KEY NOT NULL,
    text TEXT NOT NULL
);
"""


class InlineHtml(HTMLParser):
    """Extrait le texte et les styles d'un paragraphe au HTML restreint du site."""

    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.parts: list[str] = []
        self.length = 0
        self.stack: list[tuple[str, int]] = []
        self.spans: list[dict] = []
        self.unknown: set[str] = set()

    def _append(self, value: str) -> None:
        self.parts.append(value)
        self.length += len(value)

    def handle_starttag(self, tag: str, attrs) -> None:
        if tag == "br":
            self._append("\n")
        elif tag in INLINE_STYLES:
            self.stack.append((tag, self.length))
        else:
            self.unknown.add(tag)

    def handle_startendtag(self, tag: str, attrs) -> None:
        self.handle_starttag(tag, attrs)

    def handle_endtag(self, tag: str) -> None:
        if tag not in INLINE_STYLES:
            return
        for index in range(len(self.stack) - 1, -1, -1):
            open_tag, start = self.stack[index]
            if open_tag == tag:
                del self.stack[index]
                if self.length > start:
                    self.spans.append({"start": start, "end": self.length, "style": INLINE_STYLES[tag]})
                return

    def handle_data(self, data: str) -> None:
        self._append(data)


def display_text_from_html(html: str, site_text: str, paragraph_id: str) -> tuple[str, list[dict]]:
    """Texte affiché, avec retours à la ligne des vers, aligné caractère par caractère sur le texte du site.

    Le site remplace chaque ``<br>`` et les blancs qui l'entourent par une espace
    dans ``text``. On conserve ici un unique ``\\n`` à la place de cette espace,
    ce qui préserve la longueur et donc les décalages des ancrages.
    """
    parser = InlineHtml()
    parser.feed(html)
    parser.close()
    if parser.unknown:
        raise ValueError(f"{paragraph_id} : balises inattendues {sorted(parser.unknown)}")
    raw = "".join(parser.parts)

    # Aligne le texte brut issu du HTML sur le champ ``text`` du site : les
    # caractères visibles doivent être identiques ; chaque suite de blancs du
    # HTML correspond à la suite de blancs du site (éventuellement vide en début
    # ou en fin), que l'on recopie telle quelle, sauf que son premier caractère
    # devient « \n » quand la suite du HTML contenait un <br>. La longueur du
    # résultat est donc exactement celle du texte du site.
    blanks = " \t\r\n"
    mapping: list[int] = []
    output: list[str] = []
    i = 0
    j = 0
    while i < len(raw):
        if raw[i] in blanks:
            end = i
            while end < len(raw) and raw[end] in blanks:
                end += 1
            site_end = j
            while site_end < len(site_text) and site_text[site_end] in blanks:
                site_end += 1
            run = list(site_text[j:site_end])
            if run and "\n" in raw[i:end]:
                run[0] = "\n"
            for _ in range(i, end):
                mapping.append(len(output))
            output.extend(run)
            i = end
            j = site_end
            continue
        if j >= len(site_text) or raw[i] != site_text[j]:
            raise ValueError(
                f"{paragraph_id} : le texte issu du HTML diffère du champ text du site "
                f"vers le caractère {j}"
            )
        mapping.append(len(output))
        output.append(site_text[j])
        i += 1
        j += 1
    mapping.append(len(output))
    rest = site_text[j:]
    if rest.strip(blanks):
        raise ValueError(f"{paragraph_id} : texte du site plus long que le HTML")
    output.extend(rest)
    display = "".join(output)

    if len(display) != len(site_text) or any(
        a != b and not (a == "\n" and b in blanks) for a, b in zip(display, site_text)
    ):
        raise ValueError(f"{paragraph_id} : alignement HTML / texte du site incorrect")

    spans = []
    for span in parser.spans:
        start = mapping[span["start"]]
        end = mapping[span["end"]]
        if end > start:
            spans.append({"start": start, "end": end, "style": span["style"]})
    spans.sort(key=lambda item: (item["start"], -item["end"], item["style"]))
    return display, spans


def normalize_search_text(value: str) -> str:
    value = unicodedata.normalize("NFC", value)
    value = value.replace("’", "'").replace("‘", "'").replace(" ", " ").replace(" ", " ")
    value = SPACE_RUN.sub(" ", value).strip().casefold()
    decomposed = unicodedata.normalize("NFKD", value)
    return "".join(character for character in decomposed if not unicodedata.combining(character))


def sha256_text(value: str) -> str:
    return hashlib.sha256(value.encode("utf-8")).hexdigest()


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def read_front_matter(path: Path) -> dict:
    text = path.read_text(encoding="utf-8")
    if not text.startswith("---"):
        raise ValueError(f"{path.name} : en-tête YAML absent")
    _, front, _rest = text.split("---", 2)
    return yaml.safe_load(front) or {}


def paragraph_list(value) -> list[str]:
    if isinstance(value, list):
        value = " ".join(str(item) for item in value)
    seen: list[str] = []
    for item in PARAGRAPH_SPLIT.split(str(value or "")):
        item = item.strip()
        if item and PARAGRAPH_ID.match(item) and item not in seen:
            seen.append(item)
    return seen


def load_annotations(site: Path, work_id: str) -> list[dict]:
    """Reproduit la sélection et l'ordre de ``ProustAnnotationsController``."""
    folder = site / "content/collections/annotations_proust/default"
    reproductions = site / "public/assets/proust/oeuvres"
    entries = []
    for path in sorted(folder.glob("*.md")):
        data = read_front_matter(path)
        if data.get("published") is False:
            continue
        if (data.get("work") or "recherche-du-temps-perdu") != work_id:
            continue
        entries.append((path.stem, data))
    entries.sort(key=lambda item: str(item[1].get("title") or "").lower())

    annotations = []
    for slug, data in entries:
        targets = []
        for row in data.get("targets") or []:
            match = str(row.get("match") or "").strip()
            if not match:
                continue
            targets.append(
                {
                    "match": match,
                    "paragraphs": paragraph_list(row.get("paragraphs")),
                    "exclude": paragraph_list(row.get("exclude")),
                }
            )
        href = str(data.get("href") or "").strip()
        if not href or not targets:
            continue

        image = None
        file_name = str(data.get("image") or "").strip()
        width = int(data.get("image_width") or 0)
        height = int(data.get("image_height") or 0)
        if file_name and width > 0 and height > 0 and Path(file_name).name == file_name:
            # Le contrôleur vérifie aussi la présence du fichier ; on la vérifie
            # quand le dossier des reproductions est disponible.
            if not reproductions.exists() or (reproductions / file_name).exists():
                image = {
                    "file": file_name,
                    "src": f"/assets/proust/oeuvres/{file_name}",
                    "width": width,
                    "height": height,
                    "credit": str(data.get("image_credit") or "").strip(),
                    "source": str(data.get("image_source") or "").strip() or None,
                }

        annotations.append(
            {
                "id": slug,
                "kind": str(data.get("kind") or "autre"),
                "label": str(data.get("title") or "").strip(),
                "href": href,
                "wikidata": str(data.get("wikidata") or "").strip() or None,
                "wikipedia": str(data.get("wikipedia") or "").strip() or None,
                "location": str(data.get("location") or "").strip() or None,
                "image": image,
                "targets": targets,
            }
        )
    return annotations


def load_annotations_from_database(path: Path) -> tuple[list[dict], dict[str, str]]:
    """Annotations d'une base déjà construite, et empreintes des fiches dont elles viennent.

    Sert quand seul le texte change et que les fiches du site ne sont pas à portée.
    """
    connection = sqlite3.connect(f"file:{path}?mode=ro", uri=True)
    try:
        annotations = []
        rows = connection.execute(
            "SELECT rowid, id, kind, label, href, wikidata, wikipedia, location, image_json FROM annotation ORDER BY priority"
        ).fetchall()
        for rowid, slug, kind, label, href, wikidata, wikipedia, location, image in rows:
            targets = connection.execute(
                "SELECT match, paragraphs_json, exclude_json FROM annotation_target WHERE annotation_rowid = ? ORDER BY position",
                (rowid,),
            ).fetchall()
            annotations.append(
                {
                    "id": slug,
                    "kind": kind,
                    "label": label,
                    "href": href,
                    "wikidata": wikidata,
                    "wikipedia": wikipedia,
                    "location": location,
                    "image": json.loads(image) if image else None,
                    "targets": [
                        {"match": match, "paragraphs": json.loads(only), "exclude": json.loads(exclude)}
                        for match, only, exclude in targets
                    ],
                }
            )
        manifest = json.loads(connection.execute("SELECT value FROM corpus_meta WHERE key = 'input_files'").fetchone()[0])
    finally:
        connection.close()
    return annotations, {name: digest for name, digest in manifest.items() if "/annotations_proust/" in name}


def build(
    site: Path,
    output: Path,
    structure_path: Path = STRUCTURE_PATH,
    annotations_from: Path | None = None,
) -> dict:
    structure = json.loads(structure_path.read_text(encoding="utf-8"))
    corpus_dir = site / "public/assets/proust/corpus"
    index_path = corpus_dir / "index.json"
    index = json.loads(index_path.read_text(encoding="utf-8"))
    if index.get("schema_version") != 1:
        raise ValueError(f"schema_version inattendu dans index.json : {index.get('schema_version')}")

    if annotations_from:
        annotations, annotation_hashes = load_annotations_from_database(annotations_from)
    else:
        annotations = load_annotations(site, WORK_ID)
        annotation_hashes = {
            str(path.relative_to(site)).replace("\\", "/"): sha256_file(path)
            for path in sorted((site / "content/collections/annotations_proust/default").glob("*.md"))
        }
    input_files = [index_path, corpus_dir / "NOTICE.txt"]
    structure_hash = sha256_file(structure_path)
    output.parent.mkdir(parents=True, exist_ok=True)
    if output.exists():
        output.unlink()

    connection = sqlite3.connect(output)
    stats = {"volumes": 0, "sections": 0, "paragraphs": 0, "headings": 0, "characters": 0, "words": 0}
    known_paragraphs: set[str] = set()
    try:
        connection.executescript(SCHEMA)
        next_rowid = 1
        section_rowid = 1
        for volume_entry in index["volumes"]:
            number = volume_entry["number"]
            volume_id = VOLUME_IDS[number]
            tome_path = corpus_dir / f"tome-{number}.json"
            input_files.append(tome_path)
            tome = json.loads(tome_path.read_text(encoding="utf-8"))
            if tome.get("schema_version") != 1:
                raise ValueError(f"{tome_path.name} : schema_version inattendu")
            source = tome["source"]
            revision = source["revision"]

            structure_by_paragraph: dict[str, list[dict]] = {}
            for division in structure["volumes"].get(volume_id, []):
                structure_by_paragraph.setdefault(division["before_paragraph"], []).append(division)

            ordinal = 0
            block_count = 0
            character_count = 0
            section_rows = []
            pending_titles: list[str] = []
            for section in tome["sections"]:
                first_ordinal = ordinal
                heading = section["heading"].strip()

                incipit = ""
                for paragraph in section["paragraphs"]:
                    paragraph_id = paragraph["id"]
                    if paragraph_id in known_paragraphs:
                        raise ValueError(f"identifiant de paragraphe en double : {paragraph_id}")
                    known_paragraphs.add(paragraph_id)
                    role = paragraph.get("role")
                    if role not in (None, "dedication", "title"):
                        raise ValueError(f"{paragraph_id} : rôle inconnu {role}")
                    added_layout = int(paragraph.get("restored") or 0)
                    if added_layout > CORPUS_LAYOUT:
                        raise ValueError(f"{paragraph_id} : composition {added_layout} inconnue de l'application")
                    if role == "title":
                        # Titres et sommaires de chapitres : l'application les affiche déjà, au même
                        # endroit, par ses divisions éditoriales.
                        pending_titles.append(paragraph_id)
                        continue
                    if pending_titles and paragraph_id not in structure_by_paragraph:
                        raise ValueError(f"titres sans division éditoriale avant {paragraph_id} : {pending_titles}")
                    stats["titles_covered"] = stats.get("titles_covered", 0) + len(pending_titles)
                    pending_titles.clear()
                    for division in structure_by_paragraph.pop(paragraph_id, []):
                        title = division["title"]
                        connection.execute(
                            """
                            INSERT INTO passage(
                                rowid, stable_id, volume_id, ordinal, block_type, heading_level, display_text,
                                spans_json, context_sha256, work_id, section_id, paragraph_id,
                                source_pages_json, editorial_json, added_layout
                            ) VALUES (?, ?, ?, ?, 'heading', ?, ?, '[]', ?, ?, ?, NULL, '[]', NULL, ?)
                            """,
                            (
                                next_rowid,
                                f"{WORK_ID}:{paragraph_id}:division-{division['level']}",
                                volume_id,
                                ordinal,
                                division["level"],
                                title,
                                sha256_text(title),
                                WORK_ID,
                                section["id"],
                                int(division.get("added_layout", 0)),
                            ),
                        )
                        connection.execute(
                            "INSERT INTO passage_fts(docid, search_text) VALUES (?, ?)",
                            (next_rowid, normalize_search_text(title)),
                        )
                        next_rowid += 1
                        ordinal += 1
                        block_count += 1
                        character_count += len(title)
                        stats["headings"] += 1
                    display, spans = display_text_from_html(paragraph["html"], paragraph["text"], paragraph_id)
                    if not incipit and role != "dedication":
                        incipit = paragraph["text"][:160]
                    editorial = paragraph.get("editorial_addition")
                    if editorial:
                        # Le site présente l'ajout entre crochets, précédé de sa note. L'application
                        # insère la note comme bloc distinct, ce qui laisse intact le texte (et donc
                        # les décalages) du paragraphe ; la note n'est pas indexée pour la recherche.
                        note_text = f"[{editorial['label']}. {editorial['note']}]"
                        connection.execute(
                            """
                            INSERT INTO passage(
                                rowid, stable_id, volume_id, ordinal, block_type, heading_level, display_text,
                                spans_json, context_sha256, work_id, section_id, paragraph_id,
                                source_pages_json, editorial_json
                            ) VALUES (?, ?, ?, ?, 'editorial_note', NULL, ?, ?, ?, ?, ?, NULL, '[]', ?)
                            """,
                            (
                                next_rowid,
                                f"{WORK_ID}:{paragraph_id}:note",
                                volume_id,
                                ordinal,
                                note_text,
                                json.dumps(
                                    [{"start": 0, "end": len(note_text), "style": "italic"}],
                                    separators=(",", ":"),
                                ),
                                sha256_text(note_text),
                                WORK_ID,
                                section["id"],
                                json.dumps(editorial, ensure_ascii=False, separators=(",", ":")),
                            ),
                        )
                        next_rowid += 1
                        ordinal += 1
                        block_count += 1
                        character_count += len(note_text)
                        stats["editorial_notes"] = stats.get("editorial_notes", 0) + 1
                    connection.execute(
                        """
                        INSERT INTO passage(
                            rowid, stable_id, volume_id, ordinal, block_type, heading_level, display_text,
                            spans_json, context_sha256, work_id, section_id, paragraph_id,
                            source_pages_json, editorial_json, added_layout
                        ) VALUES (?, ?, ?, ?, ?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                        (
                            next_rowid,
                            f"{WORK_ID}:{paragraph_id}",
                            volume_id,
                            ordinal,
                            "dedication" if role == "dedication" else "paragraph",
                            display,
                            json.dumps(spans, ensure_ascii=False, separators=(",", ":")),
                            sha256_text(paragraph["text"]),
                            WORK_ID,
                            section["id"],
                            paragraph_id,
                            json.dumps(paragraph.get("source_pages") or [], ensure_ascii=False, separators=(",", ":")),
                            json.dumps(editorial, ensure_ascii=False, separators=(",", ":")) if editorial else None,
                            added_layout,
                        ),
                    )
                    connection.execute(
                        "INSERT INTO passage_fts(docid, search_text) VALUES (?, ?)",
                        (next_rowid, normalize_search_text(paragraph["text"])),
                    )
                    next_rowid += 1
                    ordinal += 1
                    block_count += 1
                    character_count += len(display)
                    stats["paragraphs"] += 1

                section_rows.append(
                    (
                        section_rowid,
                        section["id"],
                        WORK_ID,
                        volume_id,
                        section["number"],
                        section["local_number"],
                        section["display_number"],
                        heading,
                        section["word_count"],
                        first_ordinal,
                        ordinal - 1,
                        incipit,
                    )
                )
                section_rowid += 1
                stats["sections"] += 1

            connection.execute(
                """
                INSERT INTO volume(
                    id, position, title, source_page, source_revision, block_count, character_count,
                    work_id, short_title, year, slug, section_count, paragraph_count, word_count,
                    source_url, revision_timestamp, license, license_url, contributors_count,
                    source_json, scans_json
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    volume_id,
                    number,
                    tome["volume"]["title"],
                    source["wikisource_url"],
                    revision["revision_id"],
                    block_count,
                    character_count,
                    WORK_ID,
                    tome["volume"]["short_title"],
                    tome["volume"].get("year"),
                    tome["volume"]["slug"],
                    len(tome["sections"]),
                    tome["paragraph_count"],
                    tome["word_count"],
                    source["wikisource_url"],
                    revision["revision_timestamp"],
                    source["transcription_license"],
                    source["transcription_license_url"],
                    len(source.get("contributors") or []),
                    json.dumps(source, ensure_ascii=False, separators=(",", ":")),
                    json.dumps(tome.get("scans") or [], ensure_ascii=False, separators=(",", ":")),
                ),
            )
            connection.executemany(
                """
                INSERT INTO section(
                    rowid, id, work_id, volume_id, number, local_number, display_number, heading,
                    word_count, first_ordinal, last_ordinal, incipit
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                section_rows,
            )
            if structure_by_paragraph:
                raise ValueError(f"{volume_id} : divisions éditoriales non placées {sorted(structure_by_paragraph)}")
            stats["volumes"] += 1
            stats["characters"] += character_count
            stats["words"] += tome["word_count"]

        unknown_targets = 0
        for priority, annotation in enumerate(annotations):
            cursor = connection.execute(
                """
                INSERT INTO annotation(id, work_id, kind, label, href, wikidata, wikipedia, location, image_json, priority)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    annotation["id"],
                    WORK_ID,
                    annotation["kind"],
                    annotation["label"],
                    annotation["href"],
                    annotation["wikidata"],
                    annotation["wikipedia"],
                    annotation["location"],
                    json.dumps(annotation["image"], ensure_ascii=False, separators=(",", ":")) if annotation["image"] else None,
                    priority,
                ),
            )
            for position, target in enumerate(annotation["targets"]):
                unknown_targets += sum(
                    1 for item in target["paragraphs"] + target["exclude"] if item not in known_paragraphs
                )
                connection.execute(
                    """
                    INSERT INTO annotation_target(annotation_rowid, position, match, paragraphs_json, exclude_json)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    (
                        cursor.lastrowid,
                        position,
                        target["match"],
                        json.dumps(target["paragraphs"], ensure_ascii=False),
                        json.dumps(target["exclude"], ensure_ascii=False),
                    ),
                )
        stats["annotations"] = len(annotations)
        stats["annotations_with_image"] = sum(1 for item in annotations if item["image"])
        stats["annotation_kinds"] = {}
        for item in annotations:
            stats["annotation_kinds"][item["kind"]] = stats["annotation_kinds"].get(item["kind"], 0) + 1
        stats["annotation_unknown_paragraph_refs"] = unknown_targets

        notice = (corpus_dir / "NOTICE.txt").read_text(encoding="utf-8")
        connection.execute("INSERT INTO notice(work_id, text) VALUES (?, ?)", (WORK_ID, notice))

        digest = hashlib.sha256()
        files_manifest = {}
        file_hashes = {str(path.relative_to(site)).replace("\\", "/"): sha256_file(path) for path in input_files}
        for name, file_hash in (file_hashes | annotation_hashes).items():
            files_manifest[name] = file_hash
            digest.update(file_hash.encode("ascii"))
        digest.update(structure_hash.encode("ascii"))
        files_manifest["(application) tools/corpus/editorial_structure.json"] = structure_hash
        corpus_version = f"site-{index['imported_at'][:10]}-{digest.hexdigest()[:12]}"

        meta = {
            "schema_version": str(SCHEMA_VERSION),
            "corpus_layout": str(CORPUS_LAYOUT),
            "corpus_id": f"samp-{WORK_ID}",
            "corpus_version": corpus_version,
            "work_id": WORK_ID,
            "title": index["title"],
            "edition": json.dumps(
                {
                    "publisher": "Gallimard",
                    "year": 1946,
                    "description": "Transcription Wikisource de l’édition Gallimard 1946 (fac-similés de la série en "
                    "quinze volumes), structurée par la Société des Amis de Marcel Proust pour lireproust.fr",
                },
                ensure_ascii=False,
                separators=(",", ":"),
            ),
            "source": json.dumps(
                {
                    "site": "lireproust.fr — Société des Amis de Marcel Proust",
                    "reader_url": SITE_BASE_URL + READER_PATH,
                    "corpus_imported_at": index["imported_at"],
                    "wikisource": "Wikisource en français",
                },
                ensure_ascii=False,
                separators=(",", ":"),
            ),
            "annotations_license": json.dumps(
                {
                    "name": "CC BY-SA 4.0",
                    "url": "https://creativecommons.org/licenses/by-sa/4.0/",
                    "attribution": "Société des Amis de Marcel Proust — annotations hypertextes du lecteur",
                    "notice": "Liens posés à l’affichage par la Société des Amis de Marcel Proust ; ils ne font pas "
                    "partie de la transcription Wikisource, dont le texte n’est pas modifié.",
                },
                ensure_ascii=False,
                separators=(",", ":"),
            ),
            "site_base_url": SITE_BASE_URL,
            "reader_path": READER_PATH,
            "input_files": json.dumps(files_manifest, ensure_ascii=False, separators=(",", ":")),
        }
        connection.executemany("INSERT INTO corpus_meta(key, value) VALUES (?, ?)", meta.items())
        connection.commit()
        connection.execute("INSERT INTO passage_fts(passage_fts) VALUES ('optimize')")
        connection.execute("ANALYZE")
        connection.commit()
        connection.execute("VACUUM")
    finally:
        connection.close()

    if stats["sections"] != index["total_sections"] or stats["paragraphs"] + stats.get("titles_covered", 0) != index["total_paragraphs"]:
        raise ValueError(
            f"comptes incohérents : {stats['sections']} sections / {stats['paragraphs']} paragraphes, "
            f"attendu {index['total_sections']} / {index['total_paragraphs']}"
        )

    output.with_suffix(".version").write_text(corpus_version + "\n", encoding="utf-8")
    stats["corpus_version"] = corpus_version
    stats["database_bytes"] = output.stat().st_size
    stats["database_sha256"] = sha256_file(output)
    return stats


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("--site", required=True, type=Path, help="racine du site (recette/httpdocs)")
    parser.add_argument("--out", required=True, type=Path, help="base SQLite à produire")
    parser.add_argument("--report", type=Path, help="rapport JSON facultatif")
    parser.add_argument(
        "--annotations-from",
        type=Path,
        help="base déjà construite dont reprendre les annotations (à la place des fiches du site)",
    )
    arguments = parser.parse_args(argv)
    if arguments.annotations_from and arguments.annotations_from.resolve() == arguments.out.resolve():
        parser.error("--annotations-from doit désigner une autre base que --out")
    stats = build(arguments.site, arguments.out, annotations_from=arguments.annotations_from)
    report = json.dumps(stats, ensure_ascii=False, indent=2)
    print(report)
    if arguments.report:
        arguments.report.write_text(report + "\n", encoding="utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main())

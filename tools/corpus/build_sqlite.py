#!/usr/bin/env python3
"""Build the offline Android corpus database from locked JSONL volumes."""

from __future__ import annotations

import argparse
import json
import sqlite3
from pathlib import Path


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
    character_count INTEGER NOT NULL
);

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
    UNIQUE(volume_id, ordinal)
);

CREATE INDEX passage_volume_ordinal ON passage(volume_id, ordinal);

CREATE VIRTUAL TABLE passage_fts USING fts4(
    search_text,
    content="",
    tokenize=unicode61
);
"""


def build_database(corpus_dir: Path, output: Path) -> dict:
    lock = json.loads((corpus_dir / "manifest.lock.json").read_text(encoding="utf-8"))
    output.parent.mkdir(parents=True, exist_ok=True)
    if output.exists():
        output.unlink()

    connection = sqlite3.connect(output)
    try:
        connection.executescript(SCHEMA)
        meta = {
            "schema_version": str(lock["schema_version"]),
            "corpus_id": lock["corpus_id"],
            "edition": json.dumps(lock["edition"], ensure_ascii=False, separators=(",", ":")),
            "source": json.dumps(lock["source"], ensure_ascii=False, separators=(",", ":")),
        }
        connection.executemany("INSERT INTO corpus_meta(key, value) VALUES (?, ?)", meta.items())

        next_rowid = 1
        fts_inserted = 0
        for volume in lock["volumes"]:
            connection.execute(
                """
                INSERT INTO volume(id, position, title, source_page, source_revision, block_count, character_count)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    volume["slug"],
                    volume["order"],
                    volume["title"],
                    volume["page"],
                    volume["revision"],
                    volume["blocks"],
                    volume["characters"],
                ),
            )
            path = corpus_dir / volume["output"]
            with path.open("r", encoding="utf-8") as stream:
                for line in stream:
                    record = json.loads(line)
                    rowid = next_rowid
                    next_rowid += 1
                    connection.execute(
                        """
                        INSERT INTO passage(
                            rowid, stable_id, volume_id, ordinal, block_type, heading_level,
                            display_text, spans_json, context_sha256
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                        (
                            rowid,
                            record["id"],
                            volume["slug"],
                            record["ordinal"],
                            record["type"],
                            record["level"],
                            record["text"],
                            json.dumps(record["spans"], ensure_ascii=False, separators=(",", ":")),
                            record["context_sha256"],
                        ),
                    )
                    connection.execute(
                        "INSERT INTO passage_fts(docid, search_text) VALUES (?, ?)",
                        (rowid, record["search_text"]),
                    )
                    fts_inserted += 1
        connection.commit()
        connection.execute("VACUUM")
        connection.execute("PRAGMA optimize")

        passage_count = connection.execute("SELECT count(*) FROM passage").fetchone()[0]
        if passage_count != lock["totals"]["blocks"] or fts_inserted != passage_count:
            raise RuntimeError("Database counts differ from the locked corpus manifest")
        sample_hits = connection.execute(
            "SELECT count(*) FROM passage_fts WHERE passage_fts MATCH ?", ("madeleine",)
        ).fetchone()[0]
        return {
            "passages": passage_count,
            "fts_rows": fts_inserted,
            "sample_query_madeleine": sample_hits,
            "bytes": output.stat().st_size,
        }
    finally:
        connection.close()


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--corpus", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    print(json.dumps(build_database(args.corpus, args.out), ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

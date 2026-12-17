#!/usr/bin/env python3
"""Perform structural, encoding and contamination checks on an imported corpus."""

from __future__ import annotations

import argparse
import json
from collections import Counter
from pathlib import Path


FORBIDDEN_FRAGMENTS = (
    "Creative Commons",
    "Politique de confidentialité",
    "Récupérée de \"https://fr.wikisource.org",
)


def audit(corpus_dir: Path) -> dict:
    lock = json.loads((corpus_dir / "manifest.lock.json").read_text(encoding="utf-8"))
    seen_ids: set[str] = set()
    errors: list[str] = []
    lengths: list[int] = []
    types: Counter[str] = Counter()
    replacement_characters = 0
    total_records = 0

    for volume in lock["volumes"]:
        expected_ordinal = 0
        records = 0
        path = corpus_dir / volume["output"]
        with path.open("r", encoding="utf-8") as stream:
            for line_number, line in enumerate(stream, 1):
                record = json.loads(line)
                records += 1
                total_records += 1
                stable_id = record["id"]
                if stable_id in seen_ids:
                    errors.append(f"duplicate id: {stable_id}")
                seen_ids.add(stable_id)
                if record["ordinal"] != expected_ordinal:
                    errors.append(f"{path.name}:{line_number}: expected ordinal {expected_ordinal}")
                expected_ordinal += 1
                text = record["text"]
                lengths.append(len(text))
                types[record["type"]] += 1
                replacement_characters += text.count("\ufffd")
                if not text.strip():
                    errors.append(f"{path.name}:{line_number}: empty text")
                for forbidden in FORBIDDEN_FRAGMENTS:
                    if forbidden in text:
                        errors.append(f"{path.name}:{line_number}: UI contamination: {forbidden}")
                for span in record["spans"]:
                    if not (0 <= span["start"] < span["end"] <= len(text)):
                        errors.append(f"{path.name}:{line_number}: invalid inline span")
        if records != volume["blocks"]:
            errors.append(f"{path.name}: {records} records, expected {volume['blocks']}")

    if replacement_characters:
        errors.append(f"replacement characters: {replacement_characters}")
    if total_records != lock["totals"]["blocks"]:
        errors.append("total record count differs from manifest")

    result = {
        "ok": not errors,
        "errors": errors,
        "records": total_records,
        "types": dict(types),
        "characters": lock["totals"]["characters"],
        "min_block_length": min(lengths, default=0),
        "max_block_length": max(lengths, default=0),
    }
    return result


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--corpus", type=Path, required=True)
    args = parser.parse_args()
    result = audit(args.corpus)
    print(json.dumps(result, ensure_ascii=False, indent=2))
    return 0 if result["ok"] else 1


if __name__ == "__main__":
    raise SystemExit(main())


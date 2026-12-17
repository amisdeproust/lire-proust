#!/usr/bin/env python3
"""Acquire and normalize the Proust corpus from the public MediaWiki API."""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
import time
import unicodedata
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Iterable

from lxml import etree, html


USER_AGENT = "ProustReader/0.1 (corpus acquisition; local development)"
SPACE_RUN = re.compile(r"[ \t\r\n\f\v]+")
IGNORED_CLASSES = {
    "mw-editsection",
    "noprint",
    "navbox",
    "ws-noexport",
    "ws-summary",
}


@dataclass(frozen=True)
class InlineSpan:
    start: int
    end: int
    style: str


@dataclass(frozen=True)
class TextBlock:
    id: str
    type: str
    level: int | None
    text: str
    spans: list[InlineSpan]
    ordinal: int
    context_sha256: str


def normalize_display_text(value: str) -> str:
    """Normalize Unicode and collapsible whitespace without deleting NBSPs."""
    value = unicodedata.normalize("NFC", value)
    value = SPACE_RUN.sub(" ", value)
    return value.strip(" \t\r\n")


def normalize_search_text(value: str) -> str:
    value = normalize_display_text(value)
    value = value.replace("’", "'").replace("‘", "'").replace("\u00a0", " ").replace("\u202f", " ")
    value = value.casefold()
    decomposed = unicodedata.normalize("NFKD", value)
    return "".join(ch for ch in decomposed if not unicodedata.combining(ch))


def is_contentful(value: str) -> bool:
    return bool(value.replace("\u00a0", " ").replace("\u202f", " ").strip())


def _class_tokens(element) -> set[str]:
    return set((element.get("class") or "").split())


def _is_ignored(element) -> bool:
    current = element
    while current is not None:
        if _class_tokens(current) & IGNORED_CLASSES:
            return True
        if current.tag in {"table", "script", "style", "noscript"}:
            return True
        current = current.getparent()
    return False


def _emphasis_spans(element, normalized_text: str) -> list[InlineSpan]:
    spans: list[InlineSpan] = []
    cursor = 0
    for node in element.xpath(".//em | .//i"):
        fragment = normalize_display_text(node.text_content())
        if not fragment:
            continue
        start = normalized_text.find(fragment, cursor)
        if start < 0:
            start = normalized_text.find(fragment)
        if start >= 0:
            spans.append(InlineSpan(start=start, end=start + len(fragment), style="italic"))
            cursor = start + len(fragment)
    return spans


def extract_blocks(html_fragment: str, volume_slug: str) -> list[TextBlock]:
    root = html.fragment_fromstring(html_fragment, create_parent="div")
    candidates = root.xpath(".//h2 | .//h3 | .//h4 | .//p")
    blocks: list[TextBlock] = []
    for element in candidates:
        if _is_ignored(element):
            continue
        text = normalize_display_text(element.text_content())
        if not is_contentful(text):
            continue
        if element.tag.startswith("h"):
            block_type = "heading"
            level = int(element.tag[1]) - 1
        else:
            block_type = "paragraph"
            level = None
        ordinal = len(blocks)
        context_hash = hashlib.sha256(text.encode("utf-8")).hexdigest()
        block_id = f"wikisource-1946:{volume_slug}:{ordinal:05d}"
        blocks.append(
            TextBlock(
                id=block_id,
                type=block_type,
                level=level,
                text=text,
                spans=_emphasis_spans(element, text),
                ordinal=ordinal,
                context_sha256=context_hash,
            )
        )
    return blocks


def fetch_parse(api: str, page: str, retries: int = 3) -> dict:
    query = urllib.parse.urlencode(
        {
            "action": "parse",
            "page": page,
            "prop": "text|revid|displaytitle",
            "format": "json",
            "formatversion": "2",
        }
    )
    request = urllib.request.Request(f"{api}?{query}", headers={"User-Agent": USER_AGENT})
    for attempt in range(retries):
        try:
            with urllib.request.urlopen(request, timeout=45) as response:
                payload = json.load(response)
            if "error" in payload:
                raise RuntimeError(f"MediaWiki error for {page}: {payload['error']}")
            return payload["parse"]
        except (urllib.error.URLError, TimeoutError) as exc:
            if attempt + 1 == retries:
                raise RuntimeError(f"Unable to fetch {page}") from exc
            time.sleep(2**attempt)
    raise AssertionError("unreachable")


def write_jsonl(path: Path, blocks: Iterable[TextBlock]) -> tuple[int, int, str]:
    count = 0
    characters = 0
    digest = hashlib.sha256()
    with path.open("w", encoding="utf-8", newline="\n") as stream:
        for block in blocks:
            record = asdict(block)
            record["spans"] = [asdict(span) for span in block.spans]
            record["search_text"] = normalize_search_text(block.text)
            line = json.dumps(record, ensure_ascii=False, separators=(",", ":")) + "\n"
            stream.write(line)
            encoded = line.encode("utf-8")
            digest.update(encoded)
            count += 1
            characters += len(block.text)
    return count, characters, digest.hexdigest()


def build_corpus(manifest_path: Path, out_dir: Path) -> dict:
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    out_dir.mkdir(parents=True, exist_ok=True)
    api = manifest["source"]["api"]
    locked_volumes = []
    total_characters = 0
    total_blocks = 0
    for volume in manifest["volumes"]:
        parsed = fetch_parse(api, volume["page"])
        blocks = extract_blocks(parsed["text"], volume["slug"])
        if not blocks:
            raise RuntimeError(f"No text blocks extracted from {volume['page']}")
        output_path = out_dir / f"{volume['order']:02d}-{volume['slug']}.jsonl"
        block_count, character_count, sha256 = write_jsonl(output_path, blocks)
        total_characters += character_count
        total_blocks += block_count
        locked_volumes.append(
            {
                **volume,
                "pageid": parsed.get("pageid"),
                "revision": parsed.get("revid"),
                "displaytitle": parsed.get("displaytitle"),
                "output": output_path.name,
                "blocks": block_count,
                "characters": character_count,
                "sha256": sha256,
            }
        )
        time.sleep(0.25)

    lock = {
        "schema_version": 1,
        "corpus_id": manifest["corpus_id"],
        "edition": manifest["edition"],
        "source": manifest["source"],
        "volumes": locked_volumes,
        "totals": {"blocks": total_blocks, "characters": total_characters},
    }
    lock_bytes = (json.dumps(lock, ensure_ascii=False, indent=2) + "\n").encode("utf-8")
    (out_dir / "manifest.lock.json").write_bytes(lock_bytes)
    return lock


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser()
    parser.add_argument("--manifest", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv or sys.argv[1:])
    lock = build_corpus(args.manifest, args.out)
    print(json.dumps(lock["totals"], ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

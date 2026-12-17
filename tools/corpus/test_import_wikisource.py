from __future__ import annotations

import importlib.util
import sys
import unittest
from pathlib import Path


MODULE_PATH = Path(__file__).with_name("import_wikisource.py")
SPEC = importlib.util.spec_from_file_location("import_wikisource", MODULE_PATH)
MODULE = importlib.util.module_from_spec(SPEC)
assert SPEC.loader is not None
sys.modules[SPEC.name] = MODULE
SPEC.loader.exec_module(MODULE)


class ImportWikisourceTest(unittest.TestCase):
    def test_extracts_reading_blocks_and_italic_offsets(self):
        source = """
        <div class="mw-parser-output">
          <table><tr><td>Métadonnée à ignorer</td></tr></table>
          <h2>PREMIÈRE PARTIE</h2>
          <p>Longtemps, je me suis <em>couché de bonne heure</em>.</p>
          <p>Un espace\u00a0: français.</p>
          <p>\u00a0\u202f</p>
          <p class="ws-noexport">Navigation à ignorer</p>
        </div>
        """
        blocks = MODULE.extract_blocks(source, "swann")
        self.assertEqual(3, len(blocks))
        self.assertEqual("heading", blocks[0].type)
        self.assertEqual("Longtemps, je me suis couché de bonne heure.", blocks[1].text)
        self.assertEqual("couché de bonne heure", blocks[1].text[blocks[1].spans[0].start:blocks[1].spans[0].end])
        self.assertIn("\u00a0:", blocks[2].text)
        self.assertEqual("wikisource-1946:swann:00001", blocks[1].id)

    def test_search_normalization_is_case_accent_and_apostrophe_tolerant(self):
        value = MODULE.normalize_search_text("L’ÂME\u202f: déjà")
        self.assertEqual("l'ame : deja", value)


if __name__ == "__main__":
    unittest.main()

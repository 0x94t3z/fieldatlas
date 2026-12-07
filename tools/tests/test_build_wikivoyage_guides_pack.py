from __future__ import annotations

import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from tools.packs.build_wikivoyage_guides_pack import clean  # noqa: E402


class WikivoyageGuidesCleanTest(unittest.TestCase):
    def test_templates_inside_a_sentence_keep_their_words(self):
        # The 2026-09-01 pack read "its historical centre was declared a in 1996" (Porto).
        cases = {
            "its historical centre was declared a {{UNESCO}} in 1996.": "its historical centre was declared a UNESCO World Heritage Site in 1996.",
            "The speed limits are {{kmh|130}} on Autobahnen.": "The speed limits are 130 km/h on Autobahnen.",
            "The elevation is {{feet|5000}} or higher.": "The elevation is 5000 ft or higher.",
            "It can climb over {{celsius|38}}.": "It can climb over 38°C.",
            "Lies at the end of the {{European road|UK|A|1094}} main road.": "Lies at the end of the A1094 main road.",
            "Join the {{Routebox entry|A-7|darkblue|white}} highway.": "Join the A-7 highway.",
            "Open M–Sa {{time|10AM|5PM}}.": "Open M–Sa 10AM–5PM.",
            "An area of {{cvt|2,381,741|km2|sqmi}}.": "An area of 2,381,741 km².",
            "Fares are {{€|3.80}} or {{currency|AUD|1200}}.": "Fares are €3.80 or AUD 1200.",
            "Go to see {{Maplink|60.26|-134.74|name=Emerald Lake}} today.": "Go to see Emerald Lake today.",
            "About {{metre|300}} from the gate.": "About 300 m from the gate.",
        }
        for wikitext, expected in cases.items():
            self.assertEqual(clean(wikitext, keep_listings=False), expected)

    def test_unknown_templates_still_leave_nothing(self):
        self.assertEqual(clean("Before {{some infobox|x=1}}after.", keep_listings=False), "Before after.")


if __name__ == "__main__":
    unittest.main()

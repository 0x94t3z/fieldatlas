# Field Atlas datasets

## Collections the app offers

Field Atlas 1.4.0 lists these collections in setup and Library (`app/src/main/assets/knowledge/catalog.json`).
Each is an optional `.fapack` download, checked against the size and SHA-256 below before it is installed.
The 1.4.0 release measurements ([sets 4 to 6](docs/evaluation.md#140-release-build-on-fresh-questions-october-13)) ran with exactly these files, except the rerun of set 4 on the 7 October build, which used that build's own collections; earlier sections of the evaluation used the collections of their time.

| Collection (id) | Version | Bytes | SHA-256 | Source and snapshot | Licence | Download |
| --- | --- | ---: | --- | --- | --- | --- |
| Encyclopedia (`wikipedia-encyclopedia`) | 2026.10.12-native-compressed-preview | 10,643,533,492 | `7d41d7fbe0419d703b03d3788a55109217ef57e6fac7754165cc8ccc37654d59` | Simple English Wikipedia CirrusSearch dump, 29 December 2025; English Wikipedia vital articles by section, read 6 October 2026; English Wikipedia CirrusSearch content index, 4 October 2026 | CC BY-SA 4.0 | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-encyclopedia/tree/4a31af613133782cb6ba62d2a660a920e5a64cd6) |
| Encyclopedia: search by meaning (`encyclopedia-meaning`) | 2026.11.03 | 888,091,697 | `bccd7a189c8b8e48f3f84194a8c627858b37d6e5713adf17ddea01172fd9a78b` | bge-small-en-v1.5 vectors of every Encyclopedia passage, clustered and compressed; no text (1.4.8 and later) | CC BY-SA 4.0, MIT (encoder) | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/835614ae13dae3aa8066ce58e673e0aff67d0a9a/encyclopedia-meaning/2026.11.03) |
| Encyclopedia: search by meaning (`encyclopedia-index`) | 2026.11.02-leviathan | 244,396,881 | `2207866f20c6f51904ef39728ee4d52401dfa8b88ed2bcc42f84f2c8cf5f74db` | The Simple English Wikipedia lead sections of the Encyclopedia above (CirrusSearch dump, 29 December 2025), with bge-small-en-v1.5 vectors | CC BY-SA 4.0, MIT (encoder) | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/192878b42620bc21c4c87f7c22f86d507c6924d8/encyclopedia-index/2026.11.02-leviathan) |
| Travel guides (`wikivoyage-guides`) | 2026.12.07-leviathan | 289,935,325 | `7a2c60c32873e6ff3d521a1817f4cacb32de262a76294da37fc89f83972f483d` | English Wikivoyage pages-articles dump, 1 September 2026, one passage per section | CC BY-SA 4.0 | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/551b1c429fed8b966b32f9725a6f271cb0401864/wikivoyage-guides/2026.12.07-leviathan) |
| Travel guides: search by meaning (`wikivoyage-guides-meaning`) | 2026.12.07 | 76,479,336 | `3da681eb6bae4be3c0f0f477cc1987d51a35f1fd8706e6269d98d79a712c4764` | bge-small-en-v1.5 vectors of every Travel guides passage, clustered and compressed; no text (1.4.8 and later) | CC BY-SA 4.0, MIT (encoder) | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/551b1c429fed8b966b32f9725a6f271cb0401864/wikivoyage-guides-meaning/2026.12.07) |
| Travel places (`wikivoyage-places`) | 2026.09.1-leviathan | 215,077,879 | `c94daea43ae042048b7427fefc50abcee10a554a5a80fc359cc4fe9a273e8c63` | English Wikivoyage pages-articles dump, 1 September 2026 | CC BY-SA 4.0 | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/a27528359563795169f6e0b818537642290efab5/wikivoyage-places/2026.09.1-leviathan) |
| Vegan places (`osm-vegan-places`) | 2026.10.05-leviathan | 24,183,118 | `ace29e1c28492f88ed2c5f8dad58260ba3bbf6ea00fb21606ec720475c9ede7d` | OpenStreetMap via Overpass, 2 October 2026 | ODbL 1.0 | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/a27528359563795169f6e0b818537642290efab5/osm-vegan-places/2026.10.05-leviathan) |
| Essentials (`osm-essentials`) | 2026.10.05-leviathan | 986,143,236 | `f41811ed8fe4aa1883adb98a57cd75b60aaf30f918358eb3a5c391fc85f7e2d2` | OpenStreetMap via Overpass, 2 October 2026 | ODbL 1.0 | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/a27528359563795169f6e0b818537642290efab5/osm-essentials/2026.10.05-leviathan) |
| Cryptography & Ethereum (`crypto-ethereum`) | 2026.10.05-leviathan | 59,453,558 | `3457240f1c309da8dec2273d683eecf7480f3e3a638f8e6c7595a7800d1dd014` | EIPs, ERCs and consensus specifications at pinned commits; NIST FIPS 203/204/205, SP 800-208, IR 8547; 123 Wikipedia articles at pinned revisions | CC0 1.0, CC BY-SA 4.0, US government work, MIT (encoder) | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/a27528359563795169f6e0b818537642290efab5/crypto-ethereum/2026.10.05-leviathan) |
| Biology & longevity (`world-knowledge-biology`) | 2026.10.18 | 1,075,685,456 | `e12287e4ea0a208876131ecec9d73fc45da1322db123c8721a5e6033478e4f66` | 48,286 open-access ageing and longevity papers from PubMed Central, read 18 October 2026; OpenStax Biology 2e at a pinned revision; MedlinePlus health topic summaries, 10 October 2026, and Genetics summaries, 18 October 2026; Human Ageing Genomic Resources, 13 and 18 October 2026 | CC BY 4.0, CC0 1.0, CC BY 3.0, US government work | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/7629d755538d1ed2296d5f90ca584fbfdd6ae908/world-knowledge-biology/2026.10.18) |
| Biology & longevity: search by meaning (`biology-meaning`) | 2026.11.03 | 133,028,790 | `55ba2a229d0842233de44d59ba557cdacf18f64fe0642c68bad3ab247edb18ea` | bge-small-en-v1.5 vectors of every Biology & longevity passage, clustered and compressed; no text (1.4.8 and later) | CC BY 4.0, CC BY 3.0, CC0 1.0, US Government work, MIT (encoder) | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/835614ae13dae3aa8066ce58e673e0aff67d0a9a/biology-meaning/2026.11.03) |
| Practical skills (`practical-skills`) | 2026.11.14-leviathan | 760,913 | `19f5c8be66f4955fc99d0a70d47abe47edcb7980df3c9da83c46e679d53079f9` | USDA Complete Guide to Home Canning (2015), FEMA Are You Ready? (2020), CDC, NWS and USGS pages and fact sheets, ATP 3-50.21 (2018), fetched 13 November 2026 | US government work | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/c7d623e43d4c35db9036db8b21e4e47f5f70a0d3/practical-skills/2026.11.14-leviathan/practical-skills-2026.11.14-leviathan.fapack) |
| Mathematics: Prealgebra (`openstax-maths-stats`) | 0.1.1-leviathan | 1,601,662 | `18b66f6bb4fe3ea02495f3cc126c3a80ff3ad8f296491899c78e07a52e5ae545` | OpenStax Prealgebra 2e, its 60 numbered sections with their glossaries, extracted from openstax/osbooks-prealgebra-bundle at pinned commit 7fcdabf0364f3b308c0190557dfc961b579b374c (19 February 2026) | CC BY 4.0 | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/b528aa8c6b759f2c97e58c61d90067241554db59/openstax-maths-stats/0.1.1-leviathan/openstax-maths-stats-0.1.1-leviathan.fapack) |
| Mathematics: Introductory statistics (`openstax-introductory-statistics`) | 0.1.0-leviathan | 1,872,927 | `0ff4caf21edd5ed73ee372d5f2c2f6a942f8658ee39ce83a5f51ff0ccf0e1cb8` | OpenStax Introductory Statistics 2e, its 13 chapter introductions, 80 numbered sections with their glossaries and two appendices, extracted from openstax/osbooks-introductory-statistics-bundle at pinned commit 50ec91749080bb040b57bb40c34337cacc994cba (17 March 2026) | CC BY 4.0 | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/45005d6173dfd07d68f9a8962462d161b8be1a18/openstax-introductory-statistics/0.1.0-leviathan/openstax-introductory-statistics-0.1.0-leviathan.fapack) |
| Mathematics: Elementary algebra (`openstax-elementary-algebra`) | 0.1.0-leviathan | 1,962,817 | `3b0273a6e86d2c8f748d7eda713d991723876a47002ae339f723197b07d8f736` | OpenStax Elementary Algebra 2e, one passage per numbered section, extracted from openstax/osbooks-prealgebra-bundle at pinned commit 7fcdabf0364f3b308c0190557dfc961b579b374c (19 February 2026), read 1 December 2026 | CC BY 4.0 | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/b78deef976e0ebc46f3904824105f19832e05259/openstax-elementary-algebra/0.1.0-leviathan/openstax-elementary-algebra-0.1.0-leviathan.fapack) |

**Where to download.** Every collection is hosted on Hugging Face, in
[Field Atlas Knowledge Packs](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge) and
[Field Atlas Encyclopedia](https://huggingface.co/datasets/0x94t3z/fieldatlas-encyclopedia); the app
downloads from the pinned revisions in the table and checks each file before installing it. Only
the newest version of each collection is offered; earlier versions stay in the datasets' history,
so a link pinned to an earlier revision keeps working. The knowledge releases once published on
GitHub were retired on 14 October 2026. The files today's collections are rebuilt from (the
OpenStreetMap Overpass caches and locks, the Simple English Wikipedia spool and the source
records) are kept in [build-sources](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/97f3f321a4f7e49df2b7f8575e35a2881e8b3e8b/build-sources), whose `INDEX.json` says what became of every
file of those releases. Field Atlas 1.3.0 and older downloaded from them; update the app.

**Search.** The Travel guides, Travel places, Vegan places, Essentials and Cryptography & Ethereum versions ending in `-leviathan` hold the same passages, listings, map points and vectors as the dated versions they name, with a Leviathan 0.2.0 search index added (built by `tools/packs/index_pack_for_leviathan.py`), so every collection the app offers is searched by Leviathan. Place collections can be searched one destination at a time. They are compressed downloads; the installed size is larger. Earlier versions are no longer offered; a phone that has one keeps it, with its keyword search, until it is deleted in Library.

## Encyclopedia (October 12)

One download replaces the separate Encyclopedia and Encyclopedia in depth collections of earlier
1.4.0 builds, so a phone carries one encyclopedia instead of a growing list of shards. It combines,
without rewriting a passage:

- **Simple English Wikipedia**: lead sections of 211,159 articles from the CirrusSearch dump of
  29 December 2025 (the earlier Encyclopedia collection, below).
- **English Wikipedia vital articles by section**: 49,822 articles read on 6 October 2026, each at a
  pinned revision (the earlier Encyclopedia in depth collection, below).
- **English Wikipedia**: articles from the CirrusSearch content index dump of 4 October 2026, built in
  45 modules and merged.

8,386,572 passages in all; the merge checked that no passage was dropped or duplicated
(`origins.json`, inside the pack, records each input's size and SHA-256). Every passage keeps its
article and revision link. The database carries the app's keyword index and a Leviathan 0.2.0 index
over the same text, so the phone searches it natively. The `.fapack` (`wikipedia-encyclopedia`,
version `2026.10.12-native-compressed-preview`, schema 2) is 10,643,533,492 bytes and installs to
24,346,003,429 bytes; SHA-256 `7d41d7fbe0419d703b03d3788a55109217ef57e6fac7754165cc8ccc37654d59`;
licence CC BY-SA 4.0. It is hosted on Hugging Face at a pinned revision, and that public copy was
streamed and hashed in full before the catalog pointed to it. It is a dated snapshot, not live
information. Installing it needs room for the download and the installed database at once; the
app checks free space before it starts.

## English Wikipedia vital articles by section (October 6)

`tools/packs/build_wikipedia_sections_pack.py` builds the vital-articles part of the Encyclopedia (offered on its own as Encyclopedia in depth in earlier 1.4.0 builds): English Wikipedia's
vital articles (the 49,831 titles of `tools/data/wiki_vital_titles.json`, the Level 5 list), one
passage per section, each linked to the exact revision read. It exists because Simple English
Wikipedia defines a subject but rarely explains its causes or mechanisms.

- **Fetch:** the MediaWiki API's plain-text extracts (`prop=extracts`, with section headings),
  revision id, redirects and the disambiguation flag, one request per title, at most 3 requests a
  second across all workers (Wikimedia allows unauthenticated clients 200 a minute), with
  `maxlag=5`, `Retry-After` honoured by every worker, and a resumable JSON-lines spool. The full
  English dump is 43 GB; this reads only the listed articles.
- **Build:** offline and byte-reproducible from the spool. Each article becomes "<Article> —
  Overview" for its lead (with an "Also known as:" line of up to six useful redirect titles) and
  "<Article> — <Section> > <Subsection>" for the rest. Reference, link and bibliography sections
  are left out; past 16,000 characters an article keeps its explanatory sections before history,
  naming and reception. Formulas are written as their LaTeX source. An article without a lead is
  left out, since the app reaches an article through its lead.
- **Use in the app:** the collection is never searched. When an explanation's subject has been
  found in the Encyclopedia ("Heat pump"), the app reads that article's sections here and adds the
  ones that fit the question ("Operation" for how, "Causes" for why), within a reading budget sized
  to the phone's speed (about 20 s of reading).
- **Licence:** CC BY-SA 4.0. The build writes `ATTRIBUTION.txt` beside the pack: the credit, the
  licence, the changes made, and every article's revision link.
- **Limits:** the extracts leave out tables, images and references, so a section that was mostly
  a table is short or missing. A snapshot of 6 October 2026, not live.

**Build of 6 October 2026.** 49,822 articles, 469,919 section passages, from a spool of
1,333,975,068 bytes (SHA-256 `505c820cd21824d38aac9ab05d6b083e1e269ace739cffdd8bd4e2ea94fe1386`). The `.fapack` (`wikipedia-en-vital`, version
`2026.10.06`) is 1,389,700,139 bytes, SHA-256 `7f824902de3769c26519d050dab4a3f0c0dd90fe62c3eb54316818f0e2655271`. Nine of the 49,831 titles were disambiguation pages or had no lead and were left out. Graded blind side by side with the same build without it, reading these sections raised the fork's 31 lookup questions from 45% to 55% of the reference and our 56 development questions from 57% to 59%, so the collection was offered as recommended in earlier 1.4.0 builds; it is now part of the Encyclopedia. Its `SOURCE.json` and `ATTRIBUTION.txt` are kept in [build-sources](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/97f3f321a4f7e49df2b7f8575e35a2881e8b3e8b/build-sources/knowledge-wikipedia-en-vital-2026.10.06); the separate pack is retired.

## Emergency guides (bundled)

Bundled in the APK as `app/src/main/assets/emergency/guides.json`, so Research can answer emergency questions with no download, model or network. Built by `tools/packs/build_emergency_data.py` from the pinned list in `tools/data/emergency_sources.json`:

```sh
python3 -m pip install -r tools/packs/requirements.txt   # BeautifulSoup for HTML selection
python3 tools/packs/build_emergency_data.py fetch     # one polite request per source, raw bytes cached with SHA-256
python3 tools/packs/build_emergency_data.py build     # offline; re-checks every cached hash, byte-identical output
python3 -m unittest tools/tests/test_emergency_data.py
```

- **classifier.bin** (1737789 bytes, SHA-256 `1027d6b6acb866d4972e5a69abeecaf7722c035735140bd6a3b263f172fcaf24`, from 1.4.5): a small linear model that names the guide for a first-aid message the keyword rules found none for. It is trained on messages written by AI agents (about 2,900, plus earlier labelled test sets), contains no guide text or personal data, and rebuilds byte for byte with `tools/emergency-classifier/export.py`; see `tools/emergency-classifier/README.md` for its data and its check on a sealed set.
- **urgent.bin** (65570 bytes, SHA-256 `aefcc0dfe91086ae43ac6e23db1d1efd90e456d54db5834e223025a9d25b196d`, from 1.4.10): a small linear model that reads whether a message is about someone who is hurt, ill or in danger now. When the keyword rules pass such a message over, the answer opens with the call line; nothing else changes. It is trained on 6,951 messages (`tools/emergency-classifier/data/urgent/train.jsonl`, SHA-256 `4edec32efa1b90d0e611d546b02ab650d564c59a91afb6e638602f5e6db2a051`): the public field-test questions, the guide classifier's messages and messages written by AI agents. It contains no guide text or personal data and rebuilds byte for byte with `tools/emergency-classifier/export_urgent.py`; see the "Urgency model" section of `tools/emergency-classifier/README.md` for its data and checks.
- **guides.json** (192118 bytes, SHA-256 `79eacabcbb99f336d9e3f80f94367d4d4e9fe8622c255a473ae0571102e68d1a`, version 2026.11.01): 52 guides; in 1.4.3 electric shock (the first-aid steps of the CDC page "What to Do to Protect Yourself From Electrical Hazards", fetched 1 November 2026; the other 51 guides are byte-for-byte those of 1.4.2); in 1.4.2 eye injuries (the NIH/NLM MedlinePlus health-topic summary), the recovery position for someone unconscious but breathing (English Wikipedia, revision 1316139441), six NHS pages under the Open Government Licence v3.0 (asthma, fever in children, a knocked-out tooth, low blood sugar, poisoning and bleeding in pregnancy; attributed, not endorsed by the NHS) and the CDC's naloxone page joined, carbon monoxide poisoning (CDC/NIOSH) in 1.4.0, and the text of the 41 of 1.3.0 is unchanged. Text is *selected* from each source (headings, ranges, dropped blocks) and never edited; a test re-extracts every cached page and checks each string is an exact source block. US federal pages (CDC, NIOSH, NIH/NLM MedlinePlus health-topic summaries, NIH/NIAMS, NWS/NOAA, NPS, FEMA Ready.gov, U.S. Fire Administration) are public domain; MedlinePlus A.D.A.M. encyclopedia pages, which are copyrighted, are not used. Five guides are English Wikipedia articles at pinned revisions (CC BY-SA 4.0). Guides that assume US services or US species carry `"region": "US"`. Every guide has a recorded reading in `app/src/main/assets/emergency/audio/` (52 Ogg files, listed with their lengths in `audio/manifest.json`), made with the app's own voice so Read aloud starts at once in an emergency.
- **numbers.json** (112428 bytes, SHA-256 `4bbec9d2df4ec619a5732cb3551d8620c1e5dd447899db8147e921475b877894`, bundled as `app/src/main/assets/emergency/numbers.json`): police, ambulance, fire and general numbers for 242 countries and territories from Wikipedia's “List of emergency telephone numbers” (revision 1377218654, CC BY-SA 4.0). Research answers “what emergency number do I call in Japan?” from this table, cited, without the model.
- **Review before relying on it:** see the limits in [docs/emergency.md](docs/emergency.md#limits-you-should-know). The severe-bleeding gap (no bundled tourniquet guidance) and the Wikipedia-sourced choking and drowning guides need review by a clinician.

## Encyclopedia and travel guides from Wikimedia dumps (keyword-only builder)

`tools/packs/build_wikipedia_pack.py` builds keyword-searchable packs from Wikimedia CirrusSearch
"content" dumps, which carry each page's plain text, lead section, redirects, incoming-link
count and revision id. The same tool builds the Simple English encyclopedia and the
Wikivoyage travel guides.

- **Two steps:** `spool` streams the dump without saving it, records its SHA-256 and size,
  and keeps each article's lead, up to eight redirects as aliases and, for articles with at
  least 300 incoming links, up to 6,000 characters of body text. Disambiguation pages and
  leads under 80 characters are skipped. `build` is offline and byte-reproducible from the
  spool: it takes articles by incoming links, most linked first, until a text budget, and
  writes an "Article — Overview" passage (the lead, then aliases in a separate paragraph)
  and an "Article — Details" passage (the body excerpt). Each source links to the exact
  dumped revision (`/w/index.php?oldid=…`).
- **Template errors:** some dump text contains rendered Lua template failures. A failed
  Japanese-name template at the start of a lead is replaced by the article title ("Sapporo is
  the capital city of Hokkaidō"); other affected sentences are dropped. 4,628 Simple English
  passages contained one before this repair.
- **Licence:** CC BY-SA 4.0, with the revision link kept on every passage.
- **Limits:** a snapshot, not live. Simple English articles are shorter than English
  Wikipedia's. The full English Wikipedia dump (about 43 GB compressed) uses the same tool
  but was not built here; the connection used for this work streamed Wikimedia dumps at
  about 330 KB/s.

**Simple English Wikipedia, local build, 2 October 2026.** Dump
`simplewiki-20251229-cirrussearch-content.json.gz` (636,486,826 bytes, SHA-256
`b0fbbcc3d5055c025b51ae86c91fe7deb9e93629794e48ce49c218e49136fe27`): 278,283 pages, 211,159
articles kept, 245,100 passages. The `.fapack` (`simplewiki`, version `2025.12.29`) is
316,396,538 bytes, SHA-256
`add1984a60ff3cfd2298668e7e40b061a8581aeb24023edf3bf5370eef39a82a`. On desktop, with this pack installed alongside
Biology, Vegan places, Travel places and Travel guides, the first keyword pass took 30–300 ms
per question after the packs were open, and "What is photosynthesis?", "Tell me about Japan's
history" and "Explain climate change" each led with the named article's overview.

**Wikivoyage travel guides, local build, 2 October 2026.** Dump
`enwikivoyage-20251229-cirrussearch-content.json.gz` (234,324,021 bytes, SHA-256
`6c854abe7226ab1efb748ac672db91fb26f45d94b17e1e53f6a7e932fc6fb10a`): 33,845 pages, 25,330
guides kept, 50,495 passages, built with `--copyright-page Wikivoyage:Copyleft`. The
`.fapack` (`wikivoyage-guides`, version `2025.12.29`) is 374,600,710 bytes, SHA-256
`2684b5b664aedb15aafb905a2dffccdd059dc589d10a382fdddec17c8bef60b2`. It complements the
existing Travel places pack (one listing per venue) with each destination's prose guide.

**Wikivoyage travel guides by section, local build, 5 October 2026.** The CirrusSearch build
above flattens each guide and keeps only its opening, so a question about cash in Japan or
crossing the road in Hanoi had nothing to find. `tools/packs/build_wikivoyage_guides_pack.py` reads the
same pinned pages-articles dump as the places packs
(`enwikivoyage-20260901-pages-articles.xml.bz2`, SHA-256
`c6cebf6b109c31698e736858fd1d8dec1c41d87437aa4c4cafd7b0df88777773`) and writes one passage per
section: "Japan — Buy > Cash", "Hanoi — Stay safe > Traffic". Links keep their label; warning
and caution boxes keep their text and headline; prices ({{EUR|25}} as "EUR 25"), phone numbers,
conversions and station names are written out; map data, image captions and comments are
dropped. Transport and practical sections keep their listings as one line each; See, Do, Eat,
Drink, Sleep and Buy listings stay in the places pack. 31,672 guides, 291,092 section passages.
The `.fapack` (`wikivoyage-guides`, version `2026.09.01`) is 419,107,865 bytes, SHA-256
`1de13456098ddbf307665257e88a6f5b98f646f7aa078b18d8a1a2a8e8032c83`.
It replaces the 2025.12.29 guides pack under the same id. It is hosted on
[Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/a27528359563795169f6e0b818537642290efab5/wikivoyage-guides/2026.09.01); its
`SOURCE.json` is kept in [build-sources](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/97f3f321a4f7e49df2b7f8575e35a2881e8b3e8b/build-sources/knowledge-wikivoyage-guides-2026.09.01). Field Atlas 1.4.0 offers
this version, and later builds its `-leviathan` version; installing it switches the 2025.12.29 pack off.

On 7 December 2026 the guides were rebuilt from the same dump as `2026.12.07-leviathan`. The first
build dropped templates it did not know, so sentences lost words: "declared a in 1996" where Wikivoyage
reads "declared a UNESCO World Heritage Site in 1996". The rebuild writes out the UNESCO template, unit
and conversion templates, European road numbers, opening times, currency amounts, map links and route
boxes; templates that carry no reading text (pronunciation, markers, index entries) are still dropped.
31,674 guides, 363,882 passages; the `.fapack` is 289,935,325 bytes (660,537,344 installed), SHA-256
`7a2c60c32873e6ff3d521a1817f4cacb32de262a76294da37fc89f83972f483d`, hosted on
[Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/551b1c429fed8b966b32f9725a6f271cb0401864/wikivoyage-guides/2026.12.07-leviathan).
Its meaning pack is rebuilt to match, because a meaning pack reads passages by their position in one exact
edition.

Both CirrusSearch packs were rebuilt a second time from their spools and were byte-identical.
They were published on 2 October as releases `knowledge-simplewiki-2025.12.29` and
`knowledge-wikivoyage-guides-2025.12.29`, each carrying the `.fapack`, `SOURCE.json`, the
spool and its `.meta.json` (Wikimedia keeps CirrusSearch dumps for only a few weeks), and
`SHA256SUMS`. Both releases are retired. The Simple English Wikipedia spool, whose text the
Encyclopedia still contains, is kept with its `.meta.json` and `SOURCE.json` in
[build-sources](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/97f3f321a4f7e49df2b7f8575e35a2881e8b3e8b/build-sources/knowledge-simplewiki-2025.12.29); the flat guides pack and its spool were
dropped once the guides-by-section collection replaced them.

## Broader travel places (keyword-only builder)

`tools/packs/build_wikivoyage_places_pack.py` uses the same pinned English Wikivoyage dump and extracts six listing types: See, Do, Eat, Drink, Sleep, and Buy. Each place keeps its destination, category, address or directions, description, available hours and price, coordinates when supplied, listing check date when supplied, page revision date, and source permalink. The resulting `.fapack` uses FTS5 keyword search—**no embedding or vector build is required**. The app has a fast, source-only path for simple restaurant, café, museum, hotel, bar, and shop lookups; complex questions still use the normal research path.

The [Travel places download](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/a27528359563795169f6e0b818537642290efab5/wikivoyage-places/2026.09.1) contains 401,826 listings and 405,849 searchable chunks in a 351,581,170-byte `.fapack` (SHA-256 `1aa075cb2f5dd57415589b3a8e083d701e63f9bb87498f3da97ccbda1c3567ac`). Setup and Library offer it as Travel places. Pack verification passed, and earlier offline Infinix checks returned cited café listings for Chiang Mai and museum listings for Berlin. These checks do not establish broad answer quality. The [build command](tools/README.md#typical-flows) and source dump hash above make it reproducible. Listings cannot establish current opening, quality, or a present-day “best” ranking. The collection includes restaurant listings, so the overlapping Eat-only pack is unnecessary for most users.

## Vegan places from OpenStreetMap (keyword-only builder)

`tools/packs/build_osm_vegan_pack.py` builds one searchable listing per OpenStreetMap place tagged
`diet:vegan=only` (fully vegan), `diet:vegan=yes` (vegan options), `diet:vegan=limited`, or
`cuisine=vegan`. It exists because Wikivoyage covers few vegan venues (four Berlin listings,
one in Tokyo), while OpenStreetMap records about 2,000 vegan-tagged places in the Berlin area alone.

- **Source and licence:** OpenStreetMap data via the Overpass API, © OpenStreetMap
  contributors, [ODbL 1.0](https://www.openstreetmap.org/copyright). Every listing and the
  app's answer carry this attribution. The pack is a derived database under the same licence.
- **What a listing contains:** destination, category (Eat, Drink, Buy), name (English name
  when tagged, with the local name), vegan label, cuisine, address, hours as tagged,
  coordinates, the mapper's `check_date` when present, the data snapshot date, and a link to
  the OpenStreetMap element.
- **Destination:** the tagged address city when it is itself a city of at least 200,000
  people within 30 km (from the 5 October builds); else the most populous city of at least
  100,000 people within 30 km, else the nearest city or town within 20 km, else the tagged
  address city. Settlements come from OpenStreetMap `place=city`/`place=town` nodes fetched in
  the same run. Places with no destination are kept for keyword search but never answer
  "in <city>" questions.
- **Reproducibility:** `fetch` runs six exact-tag Overpass queries and stores every raw
  response with its SHA-256, query and Overpass `timestamp_osm_base` in `lock.json`. `build`
  is offline and byte-reproducible from that cache, and copies the lock into the pack output as
  `OVERPASS-LOCK.json`. Each response also records the Overpass endpoint it came from. Publishing
  the cache with the pack lets anyone rebuild it exactly;
  re-running `fetch` later gives newer data. `--date` requests date-pinned (attic) queries, but
  on the public server a worldwide attic query timed out after 900 s, against 81 s for current
  data.
- **Near me:** the pack adds a `place_points` table (latitude/longitude per search row). For
  "near me", "nearby" or "the city I'm in" questions, the app reads the phone's location from
  Android's location service, asking its fused, GPS and network providers at once and taking the
  first fix (GPS works offline and without Google Play Services), and keeps it on the phone. It lists the
  nearest matching places with straight-line distances and compass directions, widening from
  2 km to 15 km when little is close. A request for the *best* places ("the best vegan
  restaurants in the city I'm in") ranks the city the phone is in instead, named in the answer:
  fully vegan places first, then places the city's Wikivoyage guide also recommends, sit-down
  restaurants before cafés and fast food, and independent places before chains. When no fresh fix
  comes within 45 seconds, a last known position up to two hours old is used and the answer says how
  old it is. Location permission is requested only when such a
  question is asked; without it, the app says how to enable location or name a city instead of
  guessing.
- **`cuisine=vegan`:** queried for completeness but returned no elements; OpenStreetMap tags
  vegan venues with `diet:vegan=only`.
- **Limits:** tags record what mappers entered and when; they cannot establish current opening,
  menus, prices, or quality. There are no ratings, so a "best" answer says it is ordered by what
  the map and the travel guide record, and each listing gives its check date or says none was
  recorded.

**Local build, 2 October 2026.** 52,064 places: 3,715 fully vegan, 47,056 with vegan
options, 1,293 limited; 48,270 Eat, 1,369 Drink, 2,425 Buy. 350 places have no destination.
Examples: Berlin 2,058, London 1,486, Paris 762, New York 690, Tokyo 183, Bangkok 123,
Singapore 102, Chiang Mai 85. The `.fapack` is 40,088,517 bytes, SHA-256
`6cc944185c18de577060833645ee91a4da511c2c32df77ffc3b4dbfaf2dd8f7c`, version `2026.10.02`;
two builds from the same cache were byte-identical. The cache is 88 MB of raw Overpass JSON.
Data timestamps run from `2026-10-02T00:35:39Z` (vegan queries, `overpass-api.de`) to
`2026-10-02T03:39:03Z` (`place=town`, fetched from the `maps.mail.ru` Overpass mirror after
the main server refused further connections). It was published as release `knowledge-vegan-places-2026.10.02` (superseded by the 5 October rebuild below; the release is retired), carrying the `.fapack`, `OVERPASS-LOCK.json`, the raw-response cache (`osm-vegan-overpass-cache-2026.10.02.tar.gz`, 18.5 MB) and `SHA256SUMS`, and the in-app download catalog lists it.

**Rebuild, 5 October 2026.** Same Overpass cache, with the address-city rule above: a
restaurant whose address says Malmö was filed under Copenhagen, 28 km away in another country.
952 places changed destination, among them 107 from Cologne to Bonn, 80 from Wiesbaden to
Mainz, 54 from Amsterdam to Almere, 38 from Copenhagen to Malmö and 22 from Tijuana to San
Diego; the count of places, and of places without a destination, is unchanged. The `.fapack`
is 40,068,046 bytes, SHA-256
`4c08ac74b221890cc0d7559c717fff8762252d9d61b04a9ffdf0d3d8daf660fd`, version `2026.10.05`.
The raw cache and `OVERPASS-LOCK.json` it was built from are kept in [build-sources](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/97f3f321a4f7e49df2b7f8575e35a2881e8b3e8b/build-sources/knowledge-vegan-places-2026.10.05). Field Atlas 1.4.0 offers this version, and later builds its `-leviathan` version.

An earlier build of the same day fetched settlements with `out tags;`, which omits node
coordinates, so every place fell back to its address city and Tokyo had no listings. The
settlement queries now use `out;`, a changed query invalidates its cached response, and the
build stops if settlements arrive without coordinates.

On the Infinix X6840 (offline), "Tell me the best vegan restaurants in Berlin" and "…in
Tokyo" each returned six cited, fully vegan OpenStreetMap places in 15–17 s without running
the model. "Best vegan restaurants near me" obtained a location fix and reported that no
mapped place lies within 15 km of the test location.

## Essentials from OpenStreetMap (keyword-only builder)

`tools/packs/build_osm_essentials_pack.py` builds one listing per OpenStreetMap place a traveller
without a connection most often needs: pharmacies, hospitals and clinics; police, embassies and
consulates; ATMs and currency exchange; train, bus and ferry stations; toilets and drinking
water; supermarkets and hostels. It reuses the vegan-places pipeline above: the same exact-tag
Overpass queries archived with SHA-256 and data timestamps, the same tiling and retries, and the
same destination rule, with settlements read from the vegan-places cache (`--settlements-cache`).

- **What a listing contains:** destination, category (Health, Safety, Money, Transport,
  Toilets, Water, Buy, Sleep), type, a name (or, when untagged, the brand, operator, network or
  represented country), address, hours, and details such as emergency department, fee,
  wheelchair access and phone where mapped, with coordinates and a link to the element.
- **Near me and nearest-in-city:** `place_points` stores coordinates and the category per row,
  so "nearest pharmacy" filters by category from the index instead of reading every listing in
  a dense city. App 1.2.0 recognises pharmacies, hospitals, clinics, ATMs, exchange, toilets,
  drinking water, police, embassies, stations and supermarkets in questions. Hostels are in the
  pack but reach answers only through ordinary keyword search in 1.2.0.
- **Duplicates:** an element matching two kinds is kept once, and a place mapped twice (point
  and outline with the same name and centre) is listed once.
- **Limits:** tags can be stale. A listing cannot confirm that a pharmacy is open, a toilet is
  free, or an ATM works today.

**Local build, 3 October 2026.** 2,981,021 places from 15 Overpass kinds: 522,588 toilets,
495,089 supermarkets, 442,099 pharmacies, 368,735 drinking-water points, 243,661 ATMs,
220,752 clinics, 217,476 hospitals, 162,887 police, 101,968 train stations, 67,788 bus
stations, 62,681 hostels, 37,409 ferry terminals, 21,115 currency exchanges, 11,361 embassies
and 5,412 consulates. 127,642 have no destination. Examples: Tokyo 22,974, Paris 13,532,
London 9,423, New York 8,144, Berlin 6,644, Jakarta 5,491, Singapore 4,767, Bangkok 4,375.
The `.fapack` is 1,781,105,631 bytes, SHA-256
`e04fb8b89f627ef1cd8d0fb37f961d5d6b51acc7bc64d933d2b932db76bd6d62`, version `2026.10.02`;
two builds from the same cache were byte-identical (each took 13–17 minutes and peaked at
about 2 GB of memory on an Apple Silicon Mac). All 31 Overpass responses came from the
`maps.mail.ru` mirror, with data timestamps from `2026-10-02T08:04:36Z` to
`2026-10-02T16:29:06Z`; the raw cache is 1.0 GB, or 180 MB compressed. It was published on 3 October as release
`knowledge-essentials-2026.10.02`, carrying the `.fapack`, `OVERPASS-LOCK.json`, the cache
(`osm-essentials-overpass-cache-2026.10.02.tar.gz`) and `SHA256SUMS`; superseded by the
5 October rebuild below. The release is retired.

**Rebuild, 5 October 2026.** Same cache, with the vegan-places address-city rule. 12,823
places changed destination, among them 306 from Quezon City to Manila, 247 from El Alto to La
Paz, 216 from Cologne to Bonn and 170 from Kuala Lumpur to Petaling Jaya. Two more places are
listed (2,981,023): a place mapped twice is merged when both copies have the same title and
centre, and in two such pairs only one copy's address names a city of its own (Ernakulam,
beside Kochi; Novo Hamburgo), so the copies now carry different destinations. The `.fapack` is 1,781,015,519 bytes,
SHA-256 `a8f85f91e9716d05fa08880cea5d5e512723b3a8d32870cc910906fe75eaf6d9`, version
`2026.10.05`. The raw cache (the `2026.10.02` one) and `OVERPASS-LOCK.json` are kept in
[build-sources](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/97f3f321a4f7e49df2b7f8575e35a2881e8b3e8b/build-sources/knowledge-essentials-2026.10.05). Field Atlas 1.4.0 offers this version, and
later builds its `-leviathan` version.

The first full build failed: the coverage summary listed every type label, which exceeded the
format's 160-character limit once all kinds were fetched. The summary now uses short names, and
a test checks the limit with every kind present.

## Cryptography & Ethereum (vector builder, October 5)

`tools/packs/build_crypto_pack.py` builds a focused collection from primary sources, each pinned when
fetched and checked against the lock on every build:

- Ethereum Improvement Proposals and ERCs at `ethereum/EIPs`
  `bcdb27e330c3ba01a20c3fd1e2e592e0d04d2d47` and `ethereum/ERCs`
  `365b4c02879f3e882b91281d42b4f57b406205e9`, one passage per section, cited to the file at that
  commit. Proposals marked "Moved" are skipped in favour of the ERC repository's copy. Each
  proposal's own Copyright section is checked: two that are CC BY-NC-SA (EIP-1355, EIP-1485) are
  left out, and the rest are CC0 by their own notice or the repository's `LICENSE.md`.
- The consensus specifications at `ethereum/consensus-specs`
  `889a389f9f95d2aba52aedf233217f370772dd3d` (CC0).
- NIST FIPS 203, 204 and 205, SP 800-208 and IR 8547 (initial public draft), as published PDFs
  with recorded SHA-256; works of the US federal government, public domain in the United States.
- 123 English Wikipedia articles from `tools/data/crypto_reference_topics.json` at pinned revisions
  (CC BY-SA 4.0), through the general reference builder.

18,204 documents and 22,805 passages (7,088 EIP, 8,596 ERC, 976 specification, 92 NIST and
1,452 Wikipedia documents). `tools/packs/embed_pack.py` encodes every passage with the same BAAI
bge-small-en-v1.5 encoder the phone uses for questions (MIT), and `tools/packs/build_vector_pack.py`
adds the vectors. The `.fapack` (`crypto-ethereum`, version `2026.10.05`) is 77,678,612 bytes,
SHA-256 `b34a374145eba8fd19e118a274b045a09361af596b1ffae2aba808481b62dcd7`; its licence field is
`CC0-1.0 AND CC-BY-SA-4.0 AND LicenseRef-US-Government-Work AND MIT`. The build writes
`ATTRIBUTION.txt` (the Wikipedia revision list and change notice) and `sources.lock.json` beside
the pack. The pack and both files are hosted on
[Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/a27528359563795169f6e0b818537642290efab5/crypto-ethereum/2026.10.05). Field Atlas 1.4.0 offers it as
Cryptography & Ethereum; later builds offer its `-leviathan` version, which carries the same files.

## Mathematics: Elementary algebra (December 1)

`tools/packs/extract_openstax_elementary_algebra.py` reads OpenStax *Elementary Algebra 2e* from
a checkout of `openstax/osbooks-prealgebra-bundle` at commit
`7fcdabf0364f3b308c0190557dfc961b579b374c` (19 February 2026). At that commit the repository's `LICENSE`
and the book's collection metadata say CC BY 4.0; the publisher changed the bundle to CC BY-NC-SA on
12 March 2026, and no later revision is used. The conversion is the Prealgebra extractor's, reused
unchanged. Kept, one passage each: the 71 numbered sections, each whole, with their examples and
exercises; the last section of each chapter also carries the chapter's review exercises and practice
test, with the book's solutions; each section is followed by its glossary (44 have one). Left out: the
preface and the 10 chapter introductions; the book has no appendices. The corpus is committed as
`tools/packs/elementary_algebra/corpus.jsonl` (71 passages, SHA-256
`6ee103f511b0baf5334370098d243bdb64d03e3589db072c60cb52ebb684fda2`) and rebuilds byte for byte from that
commit.

`tools/packs/build_elementary_algebra_pack.py` builds the keyword-only pack
(`openstax-elementary-algebra`, version `0.1.0`, schema 1) the way the Prealgebra pack is built:
4,094,055 bytes, 1,698 passages, SHA-256 `e88e58be76be8e2b1e91f4e831a17728704c3e81ebc9cf4a3a2e8e7235cc8c67` with
SQLite 3.53.4 (another SQLite version writes the same passages into different bytes).
`0.1.0-leviathan`, the hosted file, holds the same passages with a Leviathan 0.2.0 index
(`index_pack_for_leviathan.py`, `build_dual_search_pack.py`, `package_search_upgrade.py --compressed`) and
installs to 5,358,887 bytes. Both carry `ATTRIBUTION.txt` inside. It has no meaning-search vectors. The
answers run is in `tools/packs/elementary_algebra/`.

## Mathematics: Introductory statistics (November 16)

`tools/packs/extract_openstax_introductory_statistics.py` reads OpenStax *Introductory Statistics 2e* from
a checkout of `openstax/osbooks-introductory-statistics-bundle` at commit
`50ec91749080bb040b57bb40c34337cacc994cba` (17 March 2026). At that commit the repository's `LICENSE`
and the book's collection metadata say CC BY 4.0; the publisher changed the bundle to CC BY-NC-SA on
19 March 2026 (commit `592cff1`), and no later revision is used. The conversion is the Prealgebra
extractor's, reused unchanged. Kept, one passage each: the 13 chapter introductions (several carry
glossary terms or a formula review), the 80 numbered sections (the labs are numbered sections in this
book) with their examples, try-it exercises, chapter review, formula review, practice, homework and
the book's solutions, each followed by its glossary (44 have one), and the appendices "Mathematical
Phrases, Symbols, and Formulas" and "Tables". Left out: the preface and the other six appendices.
Three source fixes, all to characters that would show as noise: a summation sign with an empty
zero-width superscript is written as the plain sign (11 places), and two Symbol-font private-use
characters are written as alpha and minus (4 places). The corpus is committed as
`tools/packs/introductory_statistics/corpus.jsonl` (95 passages, SHA-256
`0e2585510ea0ae1bfac2ff389a16fd9b60d8018d7f4a89bdacd11ae2c9e75fc2`) and rebuilds byte for byte from that
commit.

`tools/packs/build_introductory_statistics_pack.py` builds the keyword-only pack
(`openstax-introductory-statistics`, version `0.1.0`, schema 1) the way the Prealgebra pack is built:
3,652,129 bytes, 1,576 passages, SHA-256 `a929927b5a9ed2269aa386e65f130cffeffa440b241ad54cefd2ad8bf6208e1a` with
SQLite 3.54.0 (another SQLite version writes the same passages into different bytes).
`0.1.0-leviathan`, the hosted file, holds the same passages with a Leviathan 0.2.0 index
(`index_pack_for_leviathan.py`, `build_dual_search_pack.py`, `package_search_upgrade.py --compressed`) and
installs to 5,056,210 bytes. Both carry `ATTRIBUTION.txt` inside. It has no meaning-search vectors. The
answers run is in `tools/packs/introductory_statistics/`.

## Mathematics: Prealgebra (November 14)

`tools/packs/extract_openstax_prealgebra.py` reads OpenStax *Prealgebra 2e* from a checkout of
`openstax/osbooks-prealgebra-bundle` at commit `7fcdabf0364f3b308c0190557dfc961b579b374c` (19 February
2026). At that commit the repository's `LICENSE` and the book's own metadata say CC BY 4.0; the
publisher changed both to CC BY-NC-SA on 12 March 2026, and no later revision is used. The 60 numbered
sections are kept whole, in the book's words, each followed by its glossary; the preface, the chapter
introductions and the appendices are left out. Formulas are LaTeX converted from the book's MathML,
tables are one row to a line, and images are left out with their captions and descriptions kept. The
corpus is committed as `tools/packs/prealgebra/corpus.jsonl` (SHA-256
`8cdc11cd558c6da9058c3def92c9c55fcf6dfe3209eadd9fbde54a6591369a75`) and rebuilds byte for byte from that
commit.

`tools/packs/build_prealgebra_pack.py` builds the keyword-only pack (`openstax-maths-stats`, version
`0.1.1`, schema 1): 3,147,817 bytes, SHA-256
`ae12501c3a804666d715077fc24e5f4392663cdc744270824c65de94c1882dfc` with SQLite 3.53.4 (another SQLite
version writes the same passages into different bytes). `0.1.1-leviathan`, the hosted file, holds the
same 1,368 passages with a Leviathan 0.2.0 index and installs to 4,302,080 bytes. Both carry
`ATTRIBUTION.txt` inside. It has no meaning-search vectors.

Version 0.1.0, built for [issue #26](https://github.com/0x94t3z/fieldatlas/issues/26), was never hosted.
Before hosting, four faults were fixed in the extraction: the glossaries were missing (39 sections,
108 definitions); in 221 formulas a command ran into the next letter (`2\pir` for `2\pi r`); the
circled letters that label the parts of a question lost their circles in the pack and are now written
"(a)", "(b)"; and the bar over a repeating decimal is now `\overline{...}`. The pack also takes the
collection's own id in place of a numbered module id, carries its credits inside, and starts each
passage at the start of a line or a word. The answers run in `tools/packs/prealgebra/` was made on
0.1.0.

## Mathematics: Introductory Statistics (November 19)

`tools/packs/extract_openstax_introstats.py` reads OpenStax *Introductory Statistics 2e* from a
checkout of `openstax/osbooks-introductory-statistics-bundle` at commit
`50ec91749080bb040b57bb40c34337cacc994cba` (17 March 2026), the last revision published under CC BY
4.0; the publisher changed it to CC BY-NC-SA on 19 March 2026, and no later revision is used. The 80
numbered sections are kept whole, in the book's words, each followed by its glossary (38 sections
carry one); Appendix F (Mathematical Phrases, Symbols, and Formulas) and Appendix H (Tables) are
kept because they hold the formula and statistical tables. The preface, the chapter introductions
and the other six appendices are left out, as in Prealgebra. Formulas are LaTeX converted from the
book's MathML, tables are one row to a line, and images are left out with their captions and
descriptions kept. The conversion helpers are the Prealgebra extractor's, unchanged. The corpus is
committed as `tools/packs/introstats/corpus.jsonl` (SHA-256
`69544fba5cced43f4c52ba1e42f4b6e6a8ebd818a76dcf05bf9558f2702848ae`) and rebuilds byte for byte from
that commit.

`tools/packs/build_introstats_pack.py` builds the keyword-only pack (`openstax-maths-introstats`,
version `0.1.0`, schema 1): 3,427,170 bytes, SHA-256
`aa32ee2675df1f3c657baf61945a13da91f065140182ce73a59834e99c1c7189` with SQLite 3.53.4, installing to
3,425,871 bytes; a second build is identical. It holds 1,522 passages and carries `ATTRIBUTION.txt`
inside. The ten-question retrieval run in `tools/packs/introstats/` names the section that teaches
each question and is reproducible with `tools/packs/introstats/retrieval_check.py`. The pack is not
in the download catalog; it is available at
<https://github.com/ccheckx402/fieldatlas-introductory-statistics/releases/tag/v0.1.0> until hosting
is decided.

## Practical skills (November 10)

`tools/packs/build_practical_skills_pack.py` builds a focused collection of practical how-to guidance
quoted from works of the US federal government, listed in `tools/data/practical_skills_sources.json`
and locked at fetch time (publisher, title, edition, URL, fetch time and SHA-256 of every file). A
download shorter than the server's Content-Length, or a PDF without its closing `%%EOF`, is refused
and never locked:

- USDA, Complete Guide to Home Canning (Agriculture Information Bulletin No. 539, revised 2015):
  the introduction (without its acknowledgments) and Guides 1 to 7, read from the National Center
  for Home Food Preservation, which distributes the USDA's files.
- FEMA, Are You Ready? An In-Depth Guide to Citizen Preparedness (P-2064, September 2020), without
  its active shooter, cyberattack, financial, nuclear and pandemic sections.
- CDC pages on making, storing and finding safe water, disinfecting wells, keeping food safe after
  an emergency, home-canned foods and botulism, and flood safety.
- National Weather Service safety pages on floods, lightning, thunderstorms, hurricanes, tornadoes,
  winter weather and heat, with their watch and warning pages; the licence terms for using the
  phrase "Turn Around Don't Drown" are left out.
- USGS Fact Sheet 2025-3050 (version 1.1), its "Preparing for Future Earthquakes" section.
- US Army ATP 3-50.21 Survival (September 2018), chapters 3, 5, 6, 7 and 8 and appendix A.
  Chapter 1 (an overview of survival doctrine, with no procedure), chapter 2 (survival medicine)
  and chapter 4 (food: wild plants, trapping, butchering) are never read; passages on water from
  plants and on weapons (spears, clubs, bows and arrows, throwing sticks, slings) are left out;
  the bow and drill that lights a fire (chapter 5) and the rescue sling of appendix A stay. Water
  from plants (paragraphs 3-16 to 3-27) and table 3-1, which plain reading order gives cell by
  cell, are left out whole, by spans of lines named in the source list.

Text is *selected* and never reworded. The PDFs are read with poppler's `pdftotext`; whitespace,
line-break hyphenation (joined only for words the same source spells unbroken), running page
headers, page numbers and the chapter tabs printed in the margin are the only changes, and every
paragraph and list item is proven against the source's text before it is kept. First aid, medicine
and dosing, and the identification of wild plants, fungi or animals as food are refused paragraph by
paragraph (66 paragraphs and list items in this build); the emergency guides keep answering those, and they open
from the question alone, before any collection is searched. Web-page chrome (language and download
links, page-review dates, menu labels printed on three or more of the pages) is left out.

The USDA guides set recipes in boxes beside the text, so their food entries and recipes are read
from `pdftotext -layout`, one passage each, from the capitalised name (which may end in a note in
brackets, "CHILE SALSA (Hot Tomato-Pepper Sauce)") to the next name or table. A
recipe goes in whole (name, every ingredient line with its amount, yield and procedure) or not at
all, because in canning and pickling the proportions are what make it safe. Where a photo label is
printed into an entry's text ("Pumpkin and Winter Squash" inside the pumpkin procedure), it is found
by its smaller type and its place between two text lines in poppler's word boxes, taken out only
when its words are the entry's own name, and the entry is kept only if it then reads word for word
in both the plain and the layout reading; 6 entries come back this way. A recipe or food entry
must also carry its procedure: a process table printed beside an entry ends it at the table's
title, and such an entry is left out rather than kept without its procedure. 88 of 150 entries are
kept, 43 of them recipes with a yield; one is the salsa rule set under "RECIPES" ("The only changes
you can safely make in these salsa recipes are ..."). The others are left out: 30 where a line
still holds a second column or text run together with a table, 10 cut short by a process table, 5
out of scope, 1 recipe whose ingredient amounts could not be read with it, and 2 whose procedure
follows another recipe that is not in the pack; the other 14 capitalised names have no text under
them.
Guides 2, 3 and 6 also open with general text that their entries rely on: the acidification rule
for tomatoes, syrups for fruit (with other sweeteners), containers, weights and salts for
fermenting. 11 such paragraphs are kept, each taken from the plain reading and proven again in the layout reading's
lines that belong to no entry and no table, so a recipe box that reading order splices into the
text cannot come in with it; a step that reads its amounts from a table, a table's footnotes and
the contents pages are left out ("table sugar" is not a table). Guide 7's general text takes its
amounts from a table and stays out; Guides 4 and 5 go from their contents straight to their entries.
Tables, too, enter only whole, each row on its own line with its cells joined by " | " under the
table's headers: 168 of the 250 USDA process-time tables, each kept only when every cell sits
under a header column and every row is proven against the publisher's line, and the CDC
well-disinfection tables from their HTML rows. A recipe, food entry or table is one search chunk, so
a search never returns a procedure without its amounts or a row without its headers. A separate
check reads the finished pack and finds every table row, cell for cell, as a row of the source, no
line outside a table or recipe that is mostly numbers and units, no recipe without its ingredient
amounts, and no page chrome. 754 passages: 329 USDA, 189 ATP 3-50.21, 88 NWS, 72 CDC, 75 FEMA and
1 USGS. Thirty test questions were sealed before the build
([questions](docs/fieldtest/practical-skills.jsonl), SHA-256
`131d9882a4c78a5eea7060ad37e044ee4ebafa8fb4cd8e56e9224ff82fa61469`).

| Collection (id) | Version | Bytes | SHA-256 | Source and snapshot | Licence | Download |
| --- | --- | ---: | --- | --- | --- | --- |
| Practical skills (`practical-skills`) | 2026.11.14-leviathan | 760,913 | `19f5c8be66f4955fc99d0a70d47abe47edcb7980df3c9da83c46e679d53079f9` | USDA Complete Guide to Home Canning (2015), FEMA Are You Ready? (2020), CDC, NWS and USGS pages and fact sheets, ATP 3-50.21 (2018), fetched 13 November 2026 | US government work | [Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/c7d623e43d4c35db9036db8b21e4e47f5f70a0d3/practical-skills/2026.11.14-leviathan/practical-skills-2026.11.14-leviathan.fapack) |

The keyword-only build (`practical-skills`, version `2026.11.14`, schema 1) is 1,322,545 bytes,
SHA-256 `94aec7bfb59b4ea88db04987e0eaf8fd21d057aab32fbc25c5da6d6b0f396651`, and rebuilds byte for
byte from the locked sources. `2026.11.14-leviathan` holds the same passages with a Leviathan 0.2.0
index (`index_pack_for_leviathan.py`, `build_dual_search_pack.py`, `package_search_upgrade.py
--compressed`) and installs to 2,150,360 bytes; the Leviathan index is not byte-identical between
runs, so a rebuild has the same passages but a different SHA-256. Both carry `ATTRIBUTION.txt`
inside, and the build writes `ATTRIBUTION.txt` and `sources.lock.json` (licence
`LicenseRef-US-Government-Work`) beside them; the lock of this build is
[tools/data/practical_skills_sources.lock.json](tools/data/practical_skills_sources.lock.json). The hosted file
was built by the maintainer from a fetch on 13 November 2026, and that fetch's lock is the one committed and the one
beside the file on Hugging Face. It has no meaning-search vectors.

## Encyclopedia: search by meaning (November 2)

`tools/packs/build_encyclopedia_index_pack.py` copies the 211,112 Simple English Wikipedia lead
sections out of the installed Encyclopedia (chunk ids from `swp-` ending `:0000`, titles ending
" — Overview") byte for byte: document id, chunk id, title, source and text are checked by digest
against the Encyclopedia pack, so the app merges each passage with its Encyclopedia copy and shows
it once. `tools/packs/embed_pack.py` encodes every passage with the bge-small-en-v1.5 encoder of the
Cryptography & Ethereum pack (MIT), `tools/packs/build_vector_pack.py` adds the vectors, and the
pack is packaged with Leviathan 0.2.0 like the Encyclopedia. The `.fapack` (`encyclopedia-index`,
version `2026.11.02-leviathan`) is 244,396,881 bytes, 452,896,096 bytes installed, SHA-256
`2207866f20c6f51904ef39728ee4d52401dfa8b88ed2bcc42f84f2c8cf5f74db`; its licence field is
`CC-BY-SA-4.0 AND MIT`. It is hosted on
[Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/192878b42620bc21c4c87f7c22f86d507c6924d8/encyclopedia-index/2026.11.02-leviathan).
On an Android emulator, ten everyday questions took no longer to search with it installed than without.

## Search by meaning (November 3)

Field Atlas 1.4.8 reads a second catalog, `app/src/main/assets/knowledge/catalog-2.json`, which lists
everything in `catalog.json` plus three meaning packs that 1.4.7 and earlier cannot install. A meaning
pack holds no text: for every passage of one exact collection edition it keeps a bge-small-en-v1.5
vector (the encoder of the Cryptography & Ethereum pack, MIT), grouped into clusters and compressed
to 96 bytes, with the rowid of the passage in that edition. The phone compares a question with the
cluster centres, reads the 32 closest clusters and scores their passages from one lookup table, then
reads the passages from the collection already installed. Library offers a meaning pack only when that
exact edition is installed.

`tools/packs/embed_pack.py --binary` encodes the passages and `tools/packs/build_meaning_pack.py`
builds the pack (spherical k-means centres, residual product quantization with 96 subvectors of 256
codewords). Checked against exact search: for 30 real travel questions the travel guides pack returned
the best passage in its top 10 every time, and for Biology the best match was kept for all of 100 nudged
passage vectors used as questions (80% of the exact top 10). The Encyclopedia pack uses the same settings
and has not been checked against exact search.

| Meaning pack | Passages of | Vectors | Clusters | Bytes | Installed bytes | SHA-256 |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| `encyclopedia-meaning` | `wikipedia-encyclopedia` 2026.10.12-native-compressed-preview | 8,386,572 | 4,096 | 888,091,697 | 888,087,904 | `bccd7a189c8b8e48f3f84194a8c627858b37d6e5713adf17ddea01172fd9a78b` |
| `wikivoyage-guides-meaning` | `wikivoyage-guides` 2026.12.07-leviathan | 363,882 | 1,024 | 76,479,336 | 76,477,792 | `3da681eb6bae4be3c0f0f477cc1987d51a35f1fd8706e6269d98d79a712c4764` |
| `biology-meaning` | `world-knowledge-biology` 2026.10.18 | 900,714 | 2,048 | 133,028,790 | 133,027,168 | `55ba2a229d0842233de44d59ba557cdacf18f64fe0642c68bad3ab247edb18ea` |

The Encyclopedia and Biology packs are hosted on
[Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/835614ae13dae3aa8066ce58e673e0aff67d0a9a), version
`2026.11.03`. The travel guides meaning pack was rebuilt as version `2026.12.07` for the December guides
edition with the same encoder and settings, and is hosted on
[Hugging Face](https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/tree/551b1c429fed8b966b32f9725a6f271cb0401864/wikivoyage-guides-meaning/2026.12.07). In `catalog-2.json` the Encyclopedia meaning pack replaces the November 2 `encyclopedia-index`
(the opening of each Simple English article), which `catalog.json` still lists for 1.4.7.

## Biology & longevity (October 18)

The October 13 collection grown into a research library on ageing and longevity. It keeps every
source of the October 13 edition (below) and adds:

- **48,286 ageing and longevity papers from PubMed Central's open-access collection.** Selected
  with one PubMed Central search (the ageing, longevity, cellular senescence and calorie
  restriction subject headings, and lifespan, healthspan, senolytic, geroscience, biological age
  and epigenetic clock in titles and abstracts), limited to papers under CC BY or CC0. Each
  paper's licence and retraction status were read again from PubMed Central's open-access copy on
  18 October 2026; papers under any other licence, or marked retracted, were left out. From a
  research article the collection keeps the abstract, introduction, discussion and conclusions;
  from a review, every topic section. Methods, results tables, figures and reference lists are
  left out. Every passage names its paper, and `ARTICLES.tsv` beside the pack lists every paper
  with its authors, journal, year, DOI, licence and link.
- **MedlinePlus Genetics summaries** (US government work, public domain in the United States):
  2,830 genes and conditions.
- **Three more Human Ageing Genomic Resources databases** (CC BY 3.0): AnAge (4,645 animal
  species with their lifespans), DrugAge (3,423 lifespan results for compounds in model
  organisms) and GenDR (215 genes linked to dietary restriction).

That is 900,714 passages from 303,085 documents, searched by Leviathan on the phone. The
`.fapack` (`world-knowledge-biology`, version `2026.10.18`, schema 2) is 1,075,685,456 bytes and
installs to 2,855,220,193 bytes; SHA-256
`e12287e4ea0a208876131ecec9d73fc45da1322db123c8721a5e6033478e4f66`; licence field
`CC-BY-4.0 AND CC-BY-3.0 AND CC0-1.0 AND LicenseRef-US-Government-Work`. `ATTRIBUTION.txt`, inside
the pack and beside it on Hugging Face, carries the credits and licences of every source. Two
OpenStax books considered for it, Anatomy and Physiology 2e and Microbiology, were left out: their
pinned revisions are CC BY-NC-SA, which does not allow this use.

On 40 new longevity questions, sealed before the collection was used and graded blind, the app
gave a good answer to 7 instead of 2 with Qwen3.5 2B and to 6 instead of 4 with
Qwen3.5 4B
([details](docs/evaluation.md#biology--longevity-on-40-longevity-questions-october-18)).
Nothing in this collection is clinical guidance, and a finding in mice or worms is not evidence
that the same works in people.

Phones with the October 13 edition keep it until they update in Library, which offers the
October 18 edition as an update and switches over once it is installed.

## Biology & longevity (October 13)

A focused biology and health collection, replacing the fork's 1.2.0 pack in the download list.
It holds 9,260 passages from 6,738 documents and uses the same keyword and native (Leviathan)
search as the Encyclopedia; it has no vectors.

- **OpenStax Biology 2e** (CC BY 4.0), read at a pinned revision. Each textbook section is kept
  with its own headings; figures, captions, exercises, equations and inline footnotes are left out.
  The text is not paraphrased.
- **MedlinePlus health topic summaries** (US government work, public domain in the United States),
  from the 10 October 2026 bulk file. Summaries only, not linked articles or images.
- **Human Ageing Genomic Resources** (CC BY 3.0): GenAge human and model-organism genes,
  LongevityMap and CellAge, retrieved 13 October 2026. Each record keeps its original fields as
  labelled lines. A gene listed there is not evidence that changing it extends human life; that
  caution is stored as metadata, not presented as source text.
- **Six open-access ageing reviews from PubMed Central**, each CC BY 4.0 (PMC11647017,
  PMC10702235, PMC10090449, PMC10824251, PMC11830604, PMC12322153). PubMed showed no linked
  correction or retraction when they were selected. Figures and tables are excluded, and in-text
  pointers to them are removed while the citations beside them are kept.

The `.fapack` (`world-knowledge-biology`, version `2026.10.13`, schema 2) is 8,183,535 bytes and
installs to 27,291,455 bytes; SHA-256 `06e49130ad80d75a83275b7c0c09ac1ba47fb6ea2e3f6c5786b0426caed2b376`;
licence field `CC-BY-4.0 AND CC-BY-3.0 AND LicenseRef-US-Government-Work`. `ATTRIBUTION.txt`, inside
the pack and beside it on Hugging Face, carries the OpenStax contributor credits and licence, the
MedlinePlus and HAGR terms and each article's permissions. Collection details in Library show it
offline. Nothing in this collection is clinical guidance.

On 30 held-out biology questions, run through the app's answer pipeline with the 2B model and
graded blind by two reviewers, this collection had about twice as many correct answers as the
1.2.0 pack it replaces, with no answers flagged as harmful. One answer overstated what caloric
restriction is shown to do in humans, and questions about whether animal results prove an effect
in people remained unanswered; see [docs/evaluation.md](docs/evaluation.md) for how answers are measured.

Phones that already have 1.2.0 keep it; Library offers 2026.10.13 as the newer edition and never
replaces an installed collection by itself. The 1.2.0 pack was built by the
[vbuterin/fieldatlas fork](https://github.com/vbuterin/fieldatlas/tree/vector-search/releases/packs)
from PubMed abstracts, the Fight Aging! archive and longevity databases; Field Atlas did not
re-check the licences of those sources.

## Adding future collections

The development app accepts independently produced knowledge packs using the supported fapack manifest and SQLite schema. A topic need not have a hardcoded app entry. The canonical download catalog is `app/src/main/assets/knowledge/catalog.json`; publishing compatible entries to that file on the project repository's main branch lets users discover them through explicit **Refresh collections**. Refresh is optional provisioning, not background research networking. Installed packs work independently of catalog availability.

Keyword search is the compatibility fallback. The current vector reader supports normalized `int8-symmetric-per-vector` blobs in `chunk_vectors`. Packs using another layout or an encoder incompatible with the active encoder remain keyword-only. Encoder identity is checked again when encoding to avoid mixing vector spaces if enabled packs change mid-query. This is not support for arbitrary model/embedding formats. Pack content does not override citation or answer policies.

## Development builds and experiments

These builds were used to develop and test retrieval. None is offered in the app; they are kept so the
earlier measurements can be reproduced.

### Everyday reference preview (October 1)

#### Local semantic-search experiment — 0.3.0

The local 0.3.0 preview adds a search index to the existing 0.2.0 content;
all 2,633 source passages, titles and revision URLs were compared and are unchanged.
It uses the same hash-verified BGE-small-en-v1.5 query encoder as the installed
biology pack. This is a development artifact, not a published catalog update.

- Archive: `build/everyday-reference/final-preview/pack/pack-0.3.0.fapack`
- Size: 42,108,940 bytes; SHA-256:
  `c0142831da0017d6755b6f52c1648212c3c66b2925150abc1204e53d4a598a4a`.
- Encoder SHA-256:
  `f046db1dc724cf4f6f0a0c5917e922823b73eb1d27b8f9a9c2797f7866974804`.
- Encoding: CLS pooling, L2 normalization, 384 dimensions, int8 storage;
  query instruction applied only to queries. Three passage embedding inputs
  exceeded 512 tokens and were capped, keeping their special tokens. The actual
  source text was not shortened. Corpus text retains its original attribution;
  the [BGE encoder](https://huggingface.co/BAAI/bge-small-en-v1.5) is MIT-licensed.

The frozen probe, vectors, original database identity and query vectors are retained
under `build/reasoning-diagnosis/`. `tools/packs/build_vector_pack.py` packaged the index
and ran its quantization self-match guard. A separate run used the actual Kotlin
vector search, fusion, relevance filtering and prompt packing. The buoyancy
passage became the leading result, but generated explanations still contained
errors. Retrieval similarity is not a factual-support score or a quality pass.

#### Original keyword-only preview — 0.2.0

A separate, independently selected 60-article collection now covers physical
science, Earth/space, biology, evidence/statistics, computing and history/society.
It is fetched from original Wikimedia revisions.
The 26 earlier pinned source records are retained unchanged. This preview is not
a complete encyclopedia or a claim that generated answers meet the bounty bar.

```sh
python3 tools/packs/build_general_reference.py fetch \
  --topics tools/data/everyday_reference_topics.json \
  --cache build/everyday-reference/practical-snapshot
python3 tools/packs/build_general_reference.py build \
  --topics tools/data/everyday_reference_topics.json \
  --cache build/everyday-reference/practical-snapshot \
  --output build/everyday-reference/final-preview \
  --version 0.2.0 --preserve-paragraphs \
  --pack-id everyday-reference --title 'Everyday reference · Preview'
```

Use an existing hash-verified snapshot to reproduce the exact tested dataset;
a fresh fetch selects newer revisions. Build refuses to overwrite an existing
output. The local artifact is
`build/everyday-reference/final-preview/pack/everyday-reference-0.2.0.fapack`:
4,337,718 bytes, 1,484 sections and 2,633 chunks. Complete source paragraphs are
preserved; tables, images and math-containing paragraphs are still omitted.
There are no embeddings. Attribution, source revisions, original topic selection
and extraction counts accompany the build. The manifest carries license and
revision URLs for the imported pack.

`tools/data/everyday_reference_checks.json` contains eight frozen development questions.
Paired baseline/preview tests retain original retrieved passages and generated
answers; source coverage and answer correctness are reviewed separately.
This pack is not automatically recommended or published in the download catalog.

### General Reference pilot (development only)

`tools/packs/build_general_reference.py` builds a separate, independently selected
24-article English Wikipedia pilot across six subject areas, fetched from original Wikimedia
revisions. This is a bounded pipeline experiment, **not** a
general encyclopedia, published collection, or answer-quality certification.

```sh
python3 -m pip install -r tools/packs/requirements.txt
python3 tools/packs/build_general_reference.py fetch
python3 tools/packs/build_general_reference.py build
python3 -m unittest discover -s tools/tests -p 'test_general_reference.py'
```

Fetch uses Wikimedia's API sequentially with an identifying User-Agent, pins
each article revision and timestamp, and records response SHA-256 values in
`build/general-reference/snapshot/sources.lock.json`. Interrupted fetches reuse
hash-checked completed articles. A new topic selection requires a new cache.
Keep the entire snapshot cache: it is the reproducible input, not just the topic
list. A fresh fetch without that cache selects newer revisions and is a different
dataset. Rendered templates can also change independently of an article revision.

Build is offline, rejects incomplete/corrupt input, and refuses to overwrite an
existing output directory. It produces the app-compatible `.fapack` under
`build/general-reference/pilot/pack/`, a document spool, attribution file, source
lock, and extraction report. Text remains CC BY-SA 4.0, credited to Wikipedia
contributors through the original revision URLs; the report records transformation
and extraction limits. See [Wikimedia reuse terms](https://foundation.wikimedia.org/wiki/Policy:Terms_of_Use#7._Licensing_of_Content).

Article sections become separate documents with the article and heading path in
their titles. Navigation, reference lists, media, tables and math-containing
paragraphs are omitted. Nested lists are flattened; long paragraphs still use the
existing bounded pack chunker. Consequently this is **not** full mathematical,
table or procedure preservation. The corpus has no embeddings. Packaging tests
do not validate Android retrieval or generated answers.

`tools/data/general_reference_checks.json` freezes four development questions and
manual review criteria before the pilot's first inference comparison. Compare
model-only against the same model with the pilot, using the existing desktop
runner; do not substitute these known cases for the unchanged bounty benchmark
or call completion an accuracy pass. Phone testing and source/license review are
required before catalog publication. The website and download catalog intentionally
do not advertise this pilot.

Initial development comparison (30 September 2026): the 24-article snapshot built
690 section documents and 1,484 searchable chunks, approximately 2.46 MB packaged.
Four identical prompts were run with and without the pack through the actual Kotlin
desktop pipeline and the saved Qwen3.5 2B model. Reports are under
`build/general-reference/evaluation/{with-pack,model-only}/report.json`.
**The pilot did not pass qualitative review.** In the agriculture answer, irrelevant
writing-history evidence contaminated the explanation. The first three pack-backed
responses had no accepted citations. The current-information question refused to
invent an earthquake but needlessly cited unrelated passages. Model-only answers
also contained errors; neither configuration is an accuracy baseline.

The next gate is retrieval precision and evidence use, not more downloads. The
lexical filter can accept incidental overlap among generic instruction words;
its short-definition and two-single-word-comparison guards do not cover these
longer questions. Prompt instructions alone did not prevent subject contamination.
This is an English, keyword-only desktop diagnosis, not a measured phone result.

#### Targeted retrieval follow-up

The next run, retained at
`build/general-reference/evaluation/retrieval-fix/report.json`, uses the same
snapshot, model and four questions. Search no longer treats `which`, `only`,
`any`, `each`, `every` or `using` as content terms. For sectioned reference
articles, explicitly named parent subjects constrain which other passages can
join the evidence; multiple named subjects and cross-article mentions remain
eligible. This is a lexical precision guard, not semantic verification. It does
not solve indirect references, ambiguous names, synonyms or passage-level support.

Observed: the writing-history claim disappeared from the agriculture answer,
and the current-events question returned an evidence-gap message without unrelated
citations. The agriculture response still digressed and the networking answer
still needs factual review. The first three answers remained uncited model
explanations. The pilot is still not approved for publication; a targeted retrieval
regression fix is not a general research-quality pass.

Verification for this follow-up: the ordinary JVM suite and 11 connected Android
retrieval tests passed, including a real SQLite subject-contamination fixture.
The optimized release build passed. The existing Biology/Travel desktop regression
retained Berlin's four cited listings and the fictional-city evidence gap; the
biology and seasons model explanations still contain limitations and must not be
reported as quality passes. These checks do not constitute on-phone generated-answer
validation of the new pilot, which remains uninstalled and unpublished.

#### Expanded coverage candidate (October 1)

`tools/data/general_reference_expanded_topics.json` adds Spreadsheet and P-value to the
24-article development pilot. `fetch --seed-cache` copies and validates the original
pinned snapshots into a new cache, then fetches only additions. The original topic
list and cache are unchanged. Builds remain offline and include revision attribution.

The local 0.3.0 candidate has 26 articles and 741 sections; its pack SHA-256 is
`dd4acf112ed6d99d776b9b1f26047cea9ce9e760a54a61cae3806c2d323779ba`.
It is not published or added to the download catalog. All 24 original source records
are identical. Added revisions: P-value 1364624459 and Spreadsheet 1376895772.

Eleven known development questions were rerun with the unchanged 2B model. Added
coverage brings p-value limitations into the selected passages, but coverage alone
does not fix generated answers. For explicit two-subject comparisons, title nomination
now prefers each exact subject's Overview over shorter History/Types sections. This
restores both Database and Spreadsheet introductions; the other ten answers stayed
byte-identical in that selection-only comparison. The database answer still treats
relational properties as universal, partly reflecting overbroad source wording.
The algorithm answer still contradicts its source. Neither is a quality pass.

Local reports: `build/general-reference/evaluation/expanded-coverage/report.json`
and `build/general-reference/evaluation/comparison-coverage/report.json`.

#### Difference-question relevance follow-up

The October 1 local follow-up extends the existing single-word comparison gate
to questions such as "How does a battery differ from a capacitor?" and "How is a
battery different from a capacitor?" It also recognizes definitions preceded by
a short `In …,` qualifier without removing that qualifier from the actual source.
Ambiguous multiword comparisons and study-specific trailing clauses retain the
ordinary relevance path. This is an English lexical heuristic, not semantic
verification, and it does not alter model selection or answer instructions.

With the same 2B model and paragraph-pack database, the database/spreadsheet
question now selects **Database — Overview** instead of a document-oriented
database definition and a desktop-software history passage. The other six known
development cases retain byte-identical requests and visible answers. Results:
`build/general-reference/evaluation/qualified-difference-subjects/report.json`.
The earlier syntax-only attempt is preserved at `difference-subjects/report.json`;
it excluded the qualified definition and fell back to model knowledge, so it is
not the retained implementation by itself.

This fixes evidence selection for this question, **not its overall answer**.
The resulting model explanation still overgeneralizes database support for
unstructured content and spreadsheet updates. The pilot has no dedicated
spreadsheet article, so comparison coverage is incomplete. All generated
comparison prose remains labelled unverified. Do not publish the candidate pack
or claim a quality pass from this follow-up. Biology/Travel regression results are
at `build/desktop-evaluation/difference-subjects-regression/report.json`; Berlin's
dated listings and the fictional-fact evidence gap remain intact, while the
known biology explanation problems remain unresolved.

Verification: the full JVM suite reported 371 tests, zero failures/errors and two
skips; `:app:assembleRelease` completed successfully offline. Phone testing and
installation remain deferred; this is not a published release.

#### Rejected ranking and answer-composition experiments

Further local trials on 30 September 2026 tested section-title ranking, section
diversity, shorter answer instructions, a four-passage reference limit, and an
explicit question-coverage instruction. None justified replacing the preceding
retrieval fix. Depending on the variant, answers incorrectly denied heat transfer
through a vacuum, omitted convection, reversed the network-outage scenario, or
added unsupported historical details. All of these experimental production changes
were reverted; the targeted retrieval follow-up above remains intact.

Local reports are under `build/general-reference/evaluation/` in
`section-ranking`, `section-ranking-refined`, `concise-composition`,
`bounded-reference-retry`, and `coverage-candidate`. The earlier
`bounded-reference` run had a Gradle result-writing collision with a concurrent
test run and is not a successful execution; its retry ran sequentially. These
are known development questions, not an independent benchmark score.

After restoring the prior implementation, three fresh questions about the water
cycle, databases versus spreadsheets, and genes versus environment completed in
`fresh-checks-stable/report.json`. All remained labelled unverified model
explanations. Review still found overly absolute statements about evaporation and
when databases are required. Completion does not establish accuracy or citation
support. The ordinary JVM suite passed after restoration.

Phone validation and installation were deferred at the user's request; these
local experiments do not establish Android answer quality.

#### Controlled manual-evidence comparison

Two of the same development questions (heat transfer and networking) were run
with manually selected, unmodified pilot passages and again with automatic
retrieval. The reports are `build/general-reference/evaluation/manual-evidence/report.json`
and `build/general-reference/evaluation/automatic-evidence-control/report.json`;
the selection is `build/general-reference/evaluation/manual-selection.json`.
Model/database hashes, app-source hash and server command match between runs.
The relevance gate and prompt packing were not bypassed. All five selected heat
passages and all three selected network passages reached the recorded prompts
as excerpts. No production app code changed for this comparison.

The manual heat answer incorrectly said all three mechanisms can transfer heat
through a vacuum, despite receiving the explicit radiation/vacuum passage and
the conduction/convection material requirements. The automatic answer correctly
distinguished vacuum transfer but described photons as opposed to particles.
This is evidence of a downstream generation problem, not only missing retrieval.
It does not isolate model capability from prompt design or prove a universal
failure rate from two questions and one fixed seed.

For networking, manual selection removed distracting overlay/protocol passages
and produced a clearer local/global distinction, but the answer overgeneralized
offline video conferencing and added a confusing final connectivity qualification.
Automatic retrieval included peripheral overlay/VPN/ATM passages; its answer
introduced an unnecessary overlay explanation and framed local networking as a
fallback. Neither answer is a verified source-backed quality pass. All four
responses remained labelled unverified model explanations, consistent with the
current mixed-answer policy, which permits background knowledge and makes exact
source quotations optional. Lack of citations alone therefore does not identify
a retrieval failure.

The following investigation compares answer policies using fixed evidence,
before expanding the corpus or changing the default model. The
[diagnostic instructions](docs/evaluation.md#manual-evidence-diagnostic) explain
how to reproduce this test without changing the Android app.

#### Fixed-evidence answer-policy comparison

The same two questions and selected passages were tested with the existing strict
source-only instructions and one test-only partial-answer candidate. Reports are
`build/general-reference/evaluation/source-only-policy/report.json` and
`build/general-reference/evaluation/source-partial-policy/report.json`. Against
the preceding `manual-evidence` control, model/database identities, production
source hash, packed evidence/question suffix, system message, and other inference
request settings match. Only the user-message instruction prefix changed.

The existing source-only policy corrected the heat/vacuum distinction, but refused
the entire networking question despite the supplied network and internet
definitions. The partial-answer candidate asked for supported parts plus specific
gaps. It answered both questions and preserved the vacuum distinction, but its
network answer then contradicted its own explanation with an overly broad gap
statement. Heat examples introduced details absent from their cited excerpts.
Both policies also retained an overly narrow solids-only conduction description
from the selected context. A source-number marker is not evidence of entailment.

These observations are from two known development questions and one fixed seed,
not a pass rate. The partial-answer candidate was designed after inspecting the
strict run and therefore is not held-out validation. Neither policy is approved
as a production replacement. More data alone is not demonstrated to solve these
generation, evidence-use, and source-context limitations.

The override changes inference instructions only. Existing mixed-answer display
processing strips paraphrase citations and retains its unverified-model label;
the raw answers and displayed answers were reviewed separately. Shipping a future
policy requires consistent attribution behavior as well as independently reviewed
claim support and fresh-question checks. Test tooling checks and the ordinary JVM
suite pass; no app-default, corpus, model, or phone-installation change was made.

#### Paragraph-context implementation candidate

The local prompt builder now prefers an intact paragraph of at most 1,200
characters over its previous three-sentence window for passages longer than 700
characters. It chooses by query-term coverage and retains adjoining English
qualification/anaphora paragraphs (for example, "However" or "These"). A connected
unit that cannot fit is omitted rather than clipped. Longer unstructured
paragraphs retain the prior sentence-window fallback. Original source text and
citation mapping remain unchanged; this cannot recover text already cut by the
pack chunker and is not a semantic-support check.

Four new unit tests cover later definitions, cross-paragraph qualifications,
dependent paragraphs, and omission of oversized connected units. The eight
claim-support cases in `build/claim-support/paragraph-context/report.json` produced
raw and visible answers identical to `app-baseline`; their short passages are
unaffected. The four real-source development questions were also rerun in
`build/general-reference/evaluation/paragraph-context/report.json`.

The heat answer retained all three mechanisms and the correct vacuum distinction.
The network answer still overstates proximity/built-in capabilities as sufficient
for local communication. Agriculture still digresses into a food-loss statistic;
the current-events question still returns an evidence gap. Consequently the
context-preservation change is a **local implementation candidate, not an overall
answer-quality pass or approved release**. It does not change ranking, policies,
models, downloads or catalog publication. Phone testing and installation remain
deferred. Further quality work must address these failures before promotion.

#### Whole-paragraph pack candidate (not published)

The reference builder has an opt-in `--preserve-paragraphs` mode. It groups whole
paragraphs toward a soft 1,200-character target without character overlap; English
dependent/qualification paragraphs stay with the preceding paragraph even when
the unit exceeds the target. It cannot guarantee cross-section or semantic
completeness. The legacy default and Biology/Travel builds are unchanged.

```sh
python3 tools/packs/build_general_reference.py build --preserve-paragraphs \
  --version 0.2.0 --output build/general-reference/paragraph-pilot
```

The existing snapshot yields 1,307 chunks (longest 2,350 characters), versus 1,484
legacy chunks. Full rebuilds produced identical candidate SHA-256 values:
`13770f1ae8d2f1ea68741b8af0c4a1961902bca34662294ac5790371da9b76e5`.
A legacy rebuild still matches the original pack SHA-256
`7866c3a563c0cdbe300325a3d09368d3dc2a3d9770ceb62881b23f1de14583e9`.
Tests check lossless paragraph grouping, qualifications, deterministic packaging,
and unchanged default behavior. Only the sources listed above are used.

Seven development questions were run in
`build/general-reference/evaluation/whole-paragraph-pack/report.json`. Removing
artificial chunk boundaries did not resolve generation errors: the heat answer
still uses an inaccurate photons-versus-particles contrast and omits a requested
radiation example; networking still overstates proximity as sufficient; the genes
answer introduces unrelated correlation material; and the database answer
overgeneralizes one database category. The current-information request still
returns an evidence gap. These failures block catalog publication. A structurally
better pack is not necessarily a better answer source under the current model
and retrieval pipeline.

### Wikivoyage places to eat (optional build)

`tools/packs/build_wikivoyage_eat_pack.py` converts the pinned [1 September 2026 English Wikivoyage pages dump](https://dumps.wikimedia.org/enwikivoyage/20260901/enwikivoyage-20260901-pages-articles.xml.bz2) into one local document per `Eat` listing. Each document retains its destination, venue name, description, listing update date when present, page revision date, and a permalink to that revision. The text license is [CC BY-SA 4.0](https://en.wikivoyage.org/wiki/Wikivoyage:Copyleft). The dump SHA-256 is `c6cebf6b109c31698e736858fd1d8dec1c41d87437aa4c4cafd7b0df88777773`.

The verified local build contains 79,566 listings in a 55,047,040-byte `.fapack` (SHA-256 `adf90e6b4dfbf1da0e538862400130071c49dc56cf5d81ea005e0f5a7a141e73`). This pack is an optional build artifact, not bundled with the APK or published as a release asset. Listings can be incomplete or stale; a dated mention of a vegan option does not establish current opening, menu, or quality. The exact build command is in [tools/README.md](tools/README.md).

### Wikipedia mini (keyword-only builder)

`tools/packs/wiki_mini_build.py` selects a bounded set of articles from a Wikipedia dump and creates a general-background `.fapack` with FTS5 search. It does not require generating embeddings. See the [tool instructions](tools/README.md#typical-flows). It is a builder, not a bundled or published pack; its actual size, content, phone performance, and answer quality must be checked on the resulting artifact before making coverage claims. The source text is CC BY-SA 4.0, with attribution retained per document.

### Starter evidence pack

`fixtures/starter/documents.jsonl` contains four small, project-authored CC0 documents. It exists to prove deterministic pack construction, Android import, FTS5 retrieval, citation display, the required seasons smoke query, and the offline workflow. It is not broad coverage. Questions outside this pack can still be answered by the offline model, but those answers are uncited and are not treated as source-backed research.

Its manifest declares `demo` coverage, a short scope summary, and three example questions that are answerable from those documents. Field Atlas uses this metadata only for disclosure and query suggestions; it never treats it as model instructions.

The Starter pack is a reproducibility fixture rather than a current release asset. Build it locally with the command below; the deterministic result is 25,500 bytes with SHA-256 `51769d845dc163aa4a56a15d9ad68eb3d65f12f1649d56b2105a906c9e0c453b`.

Every JSONL row retains its document ID, title, source attribution, license, and original text. The builder applies Unicode NFKC normalization, orders documents by UTF-8 document ID, and creates paragraph-first chunks of at most 1,200 characters with 150 characters of overlap. Chunk IDs have the form `<document_id>:<zero-padded-index>`.

Build it with:

```sh
./scripts/build_starter_pack.sh
```

The command creates `build/packs/starter/content.sqlite`, canonical `manifest.json`, `SHA256SUMS`, and `fieldatlas-starter-1.0.0.fapack`. ZIP entries are uncompressed, ordered, and timestamped at the ZIP epoch so two clean builds from identical source bytes are identical.

The authoritative per-document provenance table is [fixtures/starter/LICENSES.md](fixtures/starter/LICENSES.md). No downloaded, scraped, paywalled, or third-party corpus is embedded in this starter pack.

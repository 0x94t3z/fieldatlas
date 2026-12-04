# Third-party notices

This list names the significant source and runtime components. It does not replace the licence texts and notices distributed by their copyright holders.

The app shows this list and the full licence texts it ships (Apache-2.0, llama.cpp's MIT licence, Bouncy Castle, LLVM, ONNX Runtime's MIT licence, the Supertonic voice's OpenRAIL-M licence, the Source Serif 4 and Manrope font licences, the OCR components' licences and the Rust runtime notices of the native search) under **More → Licences**.

| Component | Pinned version | License | Upstream license |
| --- | --- | --- | --- |
| `vbuterin/fieldatlas` fork, branch `vector-search` (retrieval, history, voice, pack toolchain, Biology pack; see README Acknowledgements) | commits 337d334–769e85d, merged in 4967a49 | carries this repository's Apache-2.0 LICENSE | [vbuterin/fieldatlas](https://github.com/vbuterin/fieldatlas/tree/vector-search) |
| `ggml-org/llama.cpp` | commit `60081bb2b5b3294165a4d67c5cbeebe74c868014` | MIT | [llama.cpp LICENSE](https://github.com/ggml-org/llama.cpp/blob/60081bb2b5b3294165a4d67c5cbeebe74c868014/LICENSE) |
| `Qwen/Qwen3.5-2B` / bartowski GGUF | revisions pinned in `models/compact-qwen3.5-2b.example.json` | Apache-2.0 | [Qwen3.5-2B model card](https://huggingface.co/Qwen/Qwen3.5-2B) |
| Field Atlas reader (lufiaq, Qwen3.5-2B fine-tune) GGUF | revision pinned in `models/compact-fieldatlas-reader-2b.example.json` | Apache-2.0 | [model card](https://huggingface.co/lufiaq/fieldatlas-reader-qwen3.5-2b-gguf) |
| `Qwen/Qwen3.5-4B` / bartowski GGUF (offered in 1.4.0) | revisions pinned in `models/compact-qwen3.5-4b.example.json` | Apache-2.0 | [Qwen3.5-4B model card](https://huggingface.co/Qwen/Qwen3.5-4B) |
| Vosk Android | `0.3.75` | Apache-2.0 | [Vosk API repository](https://github.com/alphacep/vosk-api) |
| Vosk small English speech model | `vosk-model-small-en-us-0.15` | Apache-2.0 | [Vosk models](https://alphacephei.com/vosk/models) |
| BGE-small vector encoder | selected and pinned by each vector fapack manifest | MIT | [BGE-small model card](https://huggingface.co/BAAI/bge-small-en-v1.5) |
| Source Serif 4 | current Google Fonts source | SIL Open Font License 1.1 | [`docs/licenses/source-serif-4-OFL.txt`](docs/licenses/source-serif-4-OFL.txt) |
| Manrope (bundled interface font) | Google Fonts variable font | SIL Open Font License 1.1 | [`docs/licenses/manrope-OFL.txt`](docs/licenses/manrope-OFL.txt) |
| AndroidX and Jetpack Compose | versions in `gradle/libs.versions.toml` | Apache-2.0 | [AndroidX license notice](https://source.android.com/docs/setup/about/licenses) |
| Kotlin | `2.1.0` | Apache-2.0 | [Kotlin license](https://github.com/JetBrains/kotlin/blob/v2.1.0/license/LICENSE.txt) |
| kotlinx.serialization | `1.4.0` | Apache-2.0 | [kotlinx.serialization LICENSE](https://github.com/Kotlin/kotlinx.serialization/blob/v1.4.0/LICENSE.txt) |
| kotlinx.coroutines | `1.7.3` | Apache-2.0 | [kotlinx.coroutines LICENSE](https://github.com/Kotlin/kotlinx.coroutines/blob/1.7.3/LICENSE.txt) |
| Apache Commons Compress | `1.28.0` | Apache-2.0 | [Commons Compress LICENSE](https://github.com/apache/commons-compress/blob/rel/commons-compress-1.28.0/LICENSE.txt) |
| Tesseract4Android (Tesseract OCR) | `4.9.0` | Apache-2.0 | [Tesseract4Android repository](https://github.com/adaptech-cz/Tesseract4Android) |
| Tesseract English model (`eng.traineddata`, bundled in the APK) | SHA-256 pinned in `ImageTextReader.kt` | Apache-2.0 | [tessdata repository](https://github.com/tesseract-ocr/tessdata) |
| PdfBox-Android (port of Apache PDFBox) | `2.0.27.0` | Apache-2.0 | [PdfBox-Android repository](https://github.com/TomRoush/PdfBox-Android) |
| Liberation Sans Regular (bundled by PdfBox-Android) | as shipped in PdfBox-Android `2.0.27.0` | SIL Open Font License 1.1 | [Liberation fonts](https://github.com/liberationfonts/liberation-fonts) |
| Adobe Glyph List and AFM metrics (bundled by PdfBox-Android) | as shipped in PdfBox-Android `2.0.27.0` | BSD-style Adobe licenses | [Adobe Glyph List](https://github.com/adobe-type-tools/agl-aglfn) |
| Bouncy Castle (`bcprov`, `bcpkix`, `bcutil`, used by PdfBox-Android for encrypted PDFs) | `1.72` (`jdk15to18`) | Bouncy Castle Licence (MIT) | [Bouncy Castle licence](https://www.bouncycastle.org/licence.html) |
| Apache Commons Codec, IO and Lang (used by Commons Compress) | `1.19.0`, `2.20.0`, `3.18.0` | Apache-2.0 | [Apache Commons](https://commons.apache.org/) |
| JNA (`libjnidispatch.so`, used by Vosk) | `5.18.1` | Apache-2.0 (dual-licensed with LGPL-2.1; used under Apache-2.0) | [JNA repository](https://github.com/java-native-access/jna) |
| Leviathan native search and Rust dependencies | Leviathan `0.2.0`, pinned by `native/leviathan/Cargo.lock` | Apache-2.0 and dependency licenses | [Upstream notices](third_party/leviathan/NOTICE) and [integration notes](native/leviathan/README.md); complete dependency notices are generated into the APK. Upstream `elstongun/leviathan` at `f1070fe525527eec8ed52bfaf014b9e927224889`, modified only to expose read interruption |
| SQLite (bundled by `androidx.sqlite:sqlite-bundled`, `libsqliteJni.so`) | as shipped in `2.7.1` | Public domain | [SQLite copyright](https://www.sqlite.org/copyright.html) |
| LLVM OpenMP runtime (`libomp.so`, from the Android NDK, used by llama.cpp) | as shipped in the pinned NDK | Apache-2.0 WITH LLVM-exception | [LLVM licence](https://llvm.org/LICENSE.txt) |
| Leptonica, libjpeg and libpng (`libleptonica.so`, `libjpeg.so`, `libpngx.so`, bundled by Tesseract4Android) | as shipped in `4.9.0` | Leptonica licence (BSD-2-Clause style), IJG licence, PNG Reference Library licence | [Tesseract4Android repository](https://github.com/adaptech-cz/Tesseract4Android) |
| sherpa-onnx (`libsherpa-onnx-jni.so` and its Kotlin TTS API, for the reading voice) | `v1.13.8`, archive SHA-256 pinned in `tools/android/fetch_sherpa_onnx.py` | Apache-2.0 | [sherpa-onnx LICENSE](https://github.com/k2-fsa/sherpa-onnx/blob/v1.13.8/LICENSE) |
| ONNX Runtime (`libonnxruntime.so`, bundled by sherpa-onnx) | `1.28.2`, as shipped in sherpa-onnx `v1.13.8` | MIT | [`docs/licenses/onnxruntime-LICENSE.txt`](docs/licenses/onnxruntime-LICENSE.txt) |
| Supertonic 3 voice (int8, prepared for sherpa-onnx; downloaded on request, not in the APK) | Hugging Face `csukuangfj2/sherpa-onnx-supertonic-3-tts-int8-2026-05-11` at `cca5a0e6c96e1d2c720986bf7e75fcc81dee3ae4`, file SHA-256s pinned in `NaturalVoice.kt` | Model weights: BigScience OpenRAIL-M; Supertone sample code: MIT | [`docs/licenses/supertonic-3-OpenRAIL-M.txt`](docs/licenses/supertonic-3-OpenRAIL-M.txt) and [Supertonic 3 model card](https://huggingface.co/Supertone/supertonic-3) |
| Emergency guide recordings (`assets/emergency/audio`, `assets/speech/natural-sample.ogg`) | made with the Supertonic 3 voice F1 by `tools/packs/build_guide_audio.py` from the bundled guide texts | Speech output of the voice above; the guide texts keep their own sources and licences | [`tools/packs/build_guide_audio.py`](tools/packs/build_guide_audio.py) |

Exact model file names, SHA-256 digests, quantization, sources, and build procedures are recorded in `MODELS.md`, the `models/*.example.json` registries, and vector-pack manifests. Answer-model weights are not committed to Git; the small offline Vosk speech model is bundled in the APK and carries its own provenance record.

The four project-authored starter documents are dedicated to the public domain under CC0-1.0. Their per-document provenance is recorded in `fixtures/starter/LICENSES.md`.

## Data in the bundled files and the downloadable collections

| Data | Used in | License | Credit and source |
| --- | --- | --- | --- |
| OpenStreetMap | Vegan places and Essentials collections | ODbL 1.0 | © OpenStreetMap contributors; [copyright](https://www.openstreetmap.org/copyright). Every listing and answer carries the credit. |
| Wikipedia (English and Simple English) | Encyclopedia collection (Simple English Wikipedia, December 2025; English Wikipedia's 49,822 vital articles by section, each at a pinned revision; English Wikipedia articles from the 4 October 2026 dump), 123 articles in Cryptography & Ethereum, four bundled emergency guides, the bundled emergency-number table (revision 1377218654) | CC BY-SA 4.0 | Wikipedia contributors; every passage links to its revision. |
| Wikivoyage (English) | Travel guides and Travel places collections | CC BY-SA 4.0 | Wikivoyage contributors; every passage links to its revision. |
| Ethereum Improvement Proposals, ERCs and consensus specifications | Cryptography & Ethereum collection | CC0 1.0 | `ethereum/EIPs`, `ethereum/ERCs` and `ethereum/consensus-specs` at the commits in `DATASETS.md`; two proposals licensed CC BY-NC-SA are left out. |
| NIST FIPS 203, 204 and 205, SP 800-208, IR 8547 | Cryptography & Ethereum collection | US government work (public domain in the United States) | National Institute of Standards and Technology |
| US federal guides on home canning, preparedness, safe water and survival | Practical skills collection | US government work (public domain in the United States) | U.S. Department of Agriculture (Complete Guide to Home Canning, 2015, read from the National Center for Home Food Preservation), FEMA (Are You Ready?, 2020), CDC, National Weather Service, U.S. Geological Survey and the U.S. Army (ATP 3-50.21, 2018); every source is named in the pack's `ATTRIBUTION.txt`. No agency endorses Field Atlas. |
| OpenStax Biology 2e | Biology & longevity collection (2026.10.13) | CC BY 4.0 | OpenStax, Rice University, and the book's authors and reviewers, named in the pack's `ATTRIBUTION.txt`; read at a pinned revision. |
| OpenStax Prealgebra 2e | Mathematics: Prealgebra collection | CC BY 4.0 | OpenStax, Rice University; Lynn Marecek, MaryAnne Anthony-Smith and Andrea Honeycutt Mathis, named in the pack's `ATTRIBUTION.txt`; read at a pinned revision of 19 February 2026, before the book's later change of licence. |
| OpenStax Introductory Statistics 2e | Mathematics: Introductory statistics collection | CC BY 4.0 | OpenStax, Rice University; Barbara Illowsky and Susan Dean, named in the pack's `ATTRIBUTION.txt`; read at a pinned revision of 17 March 2026, before the book's later change of licence. |
| OpenStax Elementary Algebra 2e | Mathematics: Elementary algebra collection | CC BY 4.0 | OpenStax, Rice University; Lynn Marecek, MaryAnne Anthony-Smith and Andrea Honeycutt Mathis, named in the pack's `ATTRIBUTION.txt`; read at a pinned revision of 19 February 2026, before the book's later change of licence. |
| MedlinePlus health topic summaries | Biology & longevity collection (2026.10.13) | US government work (public domain in the United States) | National Library of Medicine, U.S. National Institutes of Health; snapshot of 10 October 2026. |
| Human Ageing Genomic Resources (GenAge, LongevityMap, CellAge) | Biology & longevity collection (2026.10.13) | CC BY 3.0 | João Pedro de Magalhães and contributors, genomics.senescence.info; retrieved 13 October 2026. |
| Six review articles from PubMed Central (PMC11647017, PMC10702235, PMC10090449, PMC10824251, PMC11830604, PMC12322153) | Biology & longevity collection (2026.10.13) | CC BY 4.0 each | Their authors; each article's permissions are reproduced in the pack's `ATTRIBUTION.txt`. |
| PubMed abstracts, Fight Aging! archive, Human Ageing Genomic Resources | Biology & longevity 1.2.0 (from the `vbuterin/fieldatlas` fork), no longer offered but kept on phones that installed it | as declared by the pack (`public-data`) | NCBI, fightaging.org and genomics.senescence.info; see `DATASETS.md`. |
| US federal first-aid and safety pages | bundled emergency guides | public domain (US government works) | CDC, NIOSH, NIH/NLM, NIH/NIAMS, NWS/NOAA, NPS, FEMA and the U.S. Fire Administration. Use of CDC material does not imply endorsement by CDC, ATSDR, HHS or the United States Government. |
| NHS website pages (asthma attack, low blood sugar, bleeding in pregnancy, fever in children, poisoning, knocked-out tooth) | bundled emergency guides | Open Government Licence v3.0 | Information from the NHS website, as at 21 October 2026. Contains public sector information licensed under the Open Government Licence v3.0 (https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/). Not reviewed or endorsed by the NHS; no NHS logos or images are used. |

The bundled emergency guides (`app/src/main/assets/emergency/guides.json`) quote US federal government pages (CDC, NIOSH, NIH/NLM, NIH/NIAMS, NWS/NOAA, NPS, FEMA and the U.S. Fire Administration), which are public-domain works of the US government, six NHS website pages under the Open Government Licence v3.0 (each guide shows the NHS credit and its "as at" date beside the text), and four English Wikipedia articles at pinned revisions under CC BY-SA 4.0 (credit: Wikipedia contributors; each guide records its URL, revision and retrieval date). Sources, checksums and the build procedure are in `DATASETS.md` and `tools/packs/build_emergency_data.py`.

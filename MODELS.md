# Field Atlas models

[Back to the overview](README.md) · [Phone setup](docs/installation.md)

A **model** is the large local file that lets Field Atlas generate answers: the `.gguf` file its publisher offers, or a `.fapack` built from it. A file Field Atlas tested is checked against its pinned size and SHA-256 and keeps its tested settings; from v1.4.2, any other GGUF model installs as your own, untested, when the phone has the memory for it. From v1.4.5, Library warns about a file over 6.6 GB: on a 16 GB phone the largest model file that loaded was 6.55 GB. Choose the instructions that match your APK:

| App | Model to use | Where to get instructions |
| --- | --- | --- |
| [Public signed v1.1.10](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.1.10) | Qwen3 1.7B | [Model instructions at the v1.1.10 tag](https://github.com/0x94t3z/fieldatlas/blob/v1.1.10/MODELS.md) |
| [v1.2.0](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.2.0) to [v1.4.11](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.11) | Qwen3.5 2B, the default | Download in setup, or the build steps below |
| [v1.4.0](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.0) on a phone with 8 GB of memory or more, and [v1.4.2](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.2) to [v1.4.7](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.7) from 6 GB | Qwen3.5 4B, optional in 1.4.0, recommended from 8 GB in 1.4.2 to 1.4.6 and from 12 GB since 1.4.7 (offered on smaller phones, marked slow) | Download in setup or Library; see the [notes below](#qwen35-4b-in-v140-and-v142) |
| [v1.4.2](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.2) only, on a phone with 12 GB of memory | Gemma 4 26B-A4B (UD-Q2_K_XL), offered first in setup; no longer offered from v1.4.3 | An installed or imported copy is still recognised; see [Gemma 4 26B in v1.4.2](#gemma-4-26b-in-v142) |
| [v1.5.0](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.5.0) | Qwen3.5 2B reader, recommended on every phone; Qwen3.5 4B and Qwen3.5 2B stay offered | Download in setup or Library; see [the reader](#field-atlas-reader-the-default-from-v150) |

No model pack is bundled with the APK or attached to the public release. Version 1.2.0 can instead download the recommended pinned GGUF directly during setup, verify its exact size and SHA-256, and install it in app-private storage. From v1.4.2, a phone that cannot download can import the model's `.gguf` itself, downloaded on another device from the link below; building a `.fapack` is optional and needs a computer. Once installed, the model runs without internet; a knowledge pack is optional and adds inspectable local sources. The other model definitions below are alternatives for developers, not a claim that they all passed the full phone benchmark.

## Qwen3.5 2B, the default until v1.4.11

Up to v1.4.11, Field Atlas setup used `Qwen_Qwen3.5-2B-Q4_K_M.gguf`, published by bartowski from `Qwen/Qwen3.5-2B`. The GGUF is pinned at revision `7d26695454df6de5fbcce2e58681e62dae06ce43`.

- Upstream model: `Qwen/Qwen3.5-2B`
- License: Apache-2.0
- GGUF size: approximately 1.40 GB
- Expected GGUF SHA-256: `57a1085840f497d764a7fc5d346922dbde961efb54cc792ea81d694fd846a1d8`
- Expected `.fapack` SHA-256: `50326d8d18578faef80cdfd4b72ade8d090085dc57847b58bf385753eaec94c8`
- Quantization: Q4_K_M, published by bartowski
- Runtime: llama.cpp commit `60081bb2b5b3294165a4d67c5cbeebe74c868014`
- Runtime context and sampling: configured by the current app and pinned runtime, not by the model pack

Build the verified pack on a computer from the repository root:

```sh
python3 tools/packs/build_model_packs.py \
  --pack qwen3.5-2b-q4-k-m \
  --out-dir build/packs/model \
  --cache-dir build/model-cache
printf '%s  %s\n' \
  50326d8d18578faef80cdfd4b72ade8d090085dc57847b58bf385753eaec94c8 \
  build/packs/model/qwen3.5-2b-q4-k-m-1.0.0.fapack | shasum -a 256 -c -
```

Copy `build/packs/model/qwen3.5-2b-q4-k-m-1.0.0.fapack` to Android and import it through **Import a file** in setup or Library, which also accepts the pinned `.gguf` itself; or let setup download the model it offers.

The builder downloads the pinned GGUF, rejects a hash mismatch, and stores it uncompressed in a deterministic pack. Model weights are not committed to Git. The exact upstream sources and runtime profile are in [`models/compact-qwen3.5-2b.example.json`](models/compact-qwen3.5-2b.example.json).

## Field Atlas reader, the default from v1.5.0

From v1.5.0, setup recommends `fieldatlas-reader-qwen3.5-2b-Q4_K_M.gguf` on every phone; Qwen3.5 4B follows it from 12 GB of memory, and Qwen3.5 2B stays offered in setup and Library, and phones that have it keep it. The reader is a
fine-tune of `Qwen/Qwen3.5-2B` trained to answer from the numbered passages Field Atlas gives it, cite them, and say
plainly when they do not answer. It won the reader bounty (poidh #45, claim 401); the judging and every score are in
[`docs/fieldtest/reader/bounty-45-results.md`](docs/fieldtest/reader/bounty-45-results.md).

- Publisher: lufiaq, pinned at revision `79f01c4faf9b0a160e2ac902f9fd032324d3aba7`
- Upstream model: `Qwen/Qwen3.5-2B`
- License: Apache-2.0
- GGUF size: 1,312,164,768 bytes (about 1.31 GB)
- Expected GGUF SHA-256: `42052067f9d2512d1a1df72a2f66b0a15fb6038d612d3cc2e2daf5728f16541b`
- Runtime: llama.cpp commit `60081bb2b5b3294165a4d67c5cbeebe74c868014`, the version it was judged on

It answers only from the saved passages: where none answers, it says so rather than answering from memory. It was
tested inside the app on an emulator before it became the default. The exact sources are in
[`models/compact-fieldatlas-reader-2b.example.json`](models/compact-fieldatlas-reader-2b.example.json).

## Qwen3.5 0.8B, measured and not offered

A model of about one billion parameters would answer faster still. The published `Qwen/Qwen3.5-0.8B` (Q4_K_M from
bartowski, revision `f36b1ea49a332ede8fe5f389bbf5b3575ef71f48`, GGUF SHA-256
`fb044e93939a70469c905781334f5de1e6c8b608ced6cbc8c9249bd4127d9526`, 580 MB) was run on 4 December 2026 on the reader
test that judged the bounty, the same way and on the same machine as the reader:

| Measure (68 sealed questions) | Qwen3.5 0.8B | Field Atlas reader (2B) |
| --- | --- | --- |
| Correct | 22.1% | 86.8% |
| Gaps admitted | 61.9% | 95.2% |
| Answers with a number from nowhere | 4.4% | 0.0% |
| Median seconds per answer (Mac, this run) | 0.7 | 1.9 |

It is nearly three times as fast and answers one question in five correctly, so it is not offered. (The reader's 1.5 s
in the bounty results is from the judging run, on the same machine under a different load.) A model of this size
would need the training the reader had; none has been trained yet.

## Gemma 4 E2B, tried and not offered

Google's Gemma 4 E2B (QAT Q4_0, pinned at `google/gemma-4-E2B-it-qat-q4_0-gguf` revision
`675cff42a74c774d6cb76f76d8eacb49b48c9b93`, GGUF SHA-256
`fa401b55b07ee70a54c6dae3903c783a6e65064312529ea57175cb5f8dec6634`) was tried as a second choice
after 1.4.0 and was never released.

- On 180 development questions it seemed better than Qwen3.5 2B, with half as many factual
  errors. Those questions had been seen during
  development.
- On a Redmi 13C, 20 fresh questions were asked in the installed app with each model and
  graded blind by two graders. Qwen3.5 2B scored 4.65 of 10 against 3.75. Gemma still drew fewer
  grader annotations (0.12 per answer against 0.50), but scored 3 or less on 12 of the 20 (60%). Where the
  saved passages did not state every part of the answer, it often replied that the excerpts do
  not contain it, or gave one line, while Qwen3.5 2B explained.

Gemma 4 E2B is therefore not offered.

## Qwen3.5 4B in v1.4.0 and v1.4.2

Version 1.4.0 offered Qwen3.5 4B on phones with 8 GB of memory, and 1.4.1 did not. Version 1.4.2
recommends it from 8 GB, first in setup, with Qwen3.5 2B listed below it. On a 6 GB phone the 2B is
recommended and the 4B is still offered, marked slow; a 4B downloaded there waits in Library until it
is chosen. On a phone with less memory only the 2B is offered. Citing the saved passages, on 120 new questions graded blind, the
4B drew half the grader annotations of the 2B (0.30 against 0.60 per answer) and gave a good answer to 28 of them against 27
([details](docs/evaluation.md#142-release-candidate-on-fresh-questions-october-17-18)). In 1.4.2 it
answers ordinary questions from its own knowledge instead, with the passages listed under the
answer: on 40 newer questions (set 37) its average score was 41.8% of the reference answers' against 26.0% for the cited 2B, with more
grader annotations (1.93 against 0.69 per answer)
([details](docs/evaluation.md#answers-from-the-models-own-knowledge-and-a-model-for-12-gb-phones-october-19-20)). For a
subject few people write about, and for a question that asks for a single fact, it reads three saved
Encyclopedia notes first and cites them: on 105 earlier sealed fact questions whose answer it changed, graded side by side, good
answers went from 38 to 66 and grader annotations per answer from 2.79 to 1.69
([details](docs/testing-1.4.2.md#facts-from-the-saved-encyclopedia-4b)).
It has not been timed on an 8 GB phone. On a 6 GB Redmi 13C, read from its file, answers took 3 to
6 minutes from asking to the complete answer (six questions asked twice in airplane mode, October 24), and one took
47 minutes with Wi-Fi on and other apps open while Android was closing apps for memory; that is why
the 2B was recommended below 8 GB; from 1.4.7 it was recommended below 12 GB, after contributors timed the 4B at up to 5.5 minutes an answer on a 12 GB phone, and from 1.5.0 the reader is recommended on every phone. A phone that already uses it keeps it and can choose it in Library. Its pinned
file and pack are described in
[`models/compact-qwen3.5-4b.example.json`](models/compact-qwen3.5-4b.example.json) and in the
[1.4.0 model notes](https://github.com/0x94t3z/fieldatlas/blob/v1.4.0/MODELS.md#optional-larger-model).

## Gemma 4 26B in v1.4.2

**No longer offered from v1.4.3.** On a 16 GB phone (1 November 2026) it gave no answer in over
50 minutes, while Qwen3.5 4B on the same phone answered in about 8 seconds; it had only been timed on an
emulator. Setup and Library no longer offer it. Qwen3.5 4B was recommended on 12 GB phones instead up to v1.4.11; from
v1.5.0 the reader is.
A copy already on a phone, or imported from its file, is still recognised by its size and SHA-256, so it
keeps its tested settings (mapped from the file, not copied into memory); Library marks it "No longer
offered" and it can be removed there. It may be offered again once it answers in reasonable time on a
real phone.

In v1.4.2, on a phone with 12 GB of memory, setup offered Gemma 4 26B-A4B first: unsloth's UD-Q2_K_XL file of
`google/gemma-4-26B-A4B-it` (10.5 GB, Apache-2.0, SHA-256
`2a1d26dfe6ea00a467940a5728316af6edb366bbdba950d65b85d232392fb658`), described in
[`models/compact-gemma-4-26b-a4b.example.json`](models/compact-gemma-4-26b-a4b.example.json). It reasons
before it answers and answers from its own knowledge: a good answer to 27 of the 40 (68%) questions of set 37,
with 0.44 grader annotations per answer, on the desktop pipeline. It ran on a 12 GB Android emulator
(median 92 seconds an answer), never timed on a 12 GB phone, and it has no `.fapack`: setup downloaded
the pinned file and checked its size and SHA-256.

If Android closes the app while a model other than the 2B is loading, or within fifteen seconds after, the next launch answers with Qwen3.5 2B instead and a note stays in Library ("Field Atlas closed while loading Gemma 4 26B last time, so Qwen3.5 2B answers instead. Choose Gemma 4 26B here to try it again.") until a model is chosen again. Running out of memory a second time could freeze or restart the phone, which is why the larger model is not retried on its own.

## Limits and validation status

Qwen3.5 2B is a compact offline model, not a frontier model. It can miss nuance, make reasoning errors, or produce unsupported claims. Retrieval grounding reduces but does not eliminate hallucination. The Qwen3.5 pack was checksum-verified, imported, selected, and prepared on an Infinix SMART 20 / X6840; this alone does not establish answer quality or GrapheneOS compatibility. The older Qwen3 1.7B acceptance result remains identified as historical in [`docs/evidence/physical/infinix-x6840-android16/`](docs/evidence/physical/infinix-x6840-android16/).

## Additional verified pack definitions

Field Atlas can install multiple model packs and select one in Library. The registry files in
`models/` pin the exact upstream revision, artifact SHA-256, license, quantization, and
runtime profile used by the deterministic pack builder.

Build any pinned model pack with `tools/packs/build_model_packs.py`. These definitions document
compatible candidates; they are not claims that every candidate has passed the complete
physical-device benchmark.

## Speech and vector encoders

The APK bundles Vosk's `vosk-model-small-en-us-0.15` English speech model for optional
offline dictation. Its archive source, SHA-256, and Apache-2.0 license are recorded in
`app/src/main/assets/vosk-model-en-us-015/PROVENANCE.txt`. Larger Vosk models can be
packaged as AUDIO fapacks by `tools/packs/build_model_packs.py`.

Vector-capable knowledge packs include their own query encoder GGUF and declare its model,
dimension, hash, source URL, and similarity threshold in the pack manifest. The current
builder targets BGE-small English embeddings with int8 corpus vectors. Field Atlas verifies
the encoder as a declared pack artifact and falls back to keyword retrieval if it cannot be
loaded.

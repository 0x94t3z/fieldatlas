# Reader bounty results (poidh #45)

The bounty asked for a small model that reads the passages Field Atlas finds, answers from them, cites them, and says
plainly when they do not answer. Thirteen claims were posted before the 2 December 2026 deadline. This page shows how
each one was judged, every score, and why claim 401 was chosen.

![How the claims were judged](../../images/bounty45-judging.gif)

## Result

**Claim 401**, [lufiaq/fieldatlas-reader-qwen3.5-2b-gguf](https://huggingface.co/lufiaq/fieldatlas-reader-qwen3.5-2b-gguf)
(Qwen3.5-2B, Q4_K_M, 1.31 GB).

It met every requirement in the bounty post without a judgement call, had the highest strict score among the claims
the blind read placed at the top (86.8% on the sealed set), was tied for the best blind-read quality, and, as a 2B
model, is faster than the 4B models it tied with. On the same test, the stock models Field Atlas ships score 36.8% (Qwen3.5 2B) and 57.4% (Qwen3.5 4B).

![Blind-read scores, with the strict score as the gate](../../images/bounty45-results.gif)

## How each claim was judged

The rules are the ones in the bounty post, plus the answers given on the bounty page on 16 November: accuracy first,
the strict score as a gate, the blind read to rank, speed as a minimum bar and a tiebreaker between models of close
quality.

1. **File check.** The GGUF named in the claim was downloaded and its SHA-256 compared with the claim or the
   Hugging Face record. Every file matched, and every file was uploaded before its claim was posted. 415's files
   are on a Gitee release with no published hash; that release was also created before the claim.
2. **Loading.** Each file was served with llama.cpp at the version Field Atlas ships (`60081bb`). Five files (410,
   415, 417, 419, 425) were converted with newer llama.cpp tools and do not load in that version. The post does not
   name a llama.cpp version, so those five were run on current llama.cpp (`b12900`) instead. As a control, claims
   401, 420, 421 and the stock 2B were run on both versions: 401 and 421 gave the same 68 answers, word for word,
   and 420 and the stock 2B differed on one answer each.
3. **Strict score (the gate).** `tools/evaluation/reader_bench.py`, temperature 0, thinking off, on the 60 public dev
   questions and the 68 sealed questions (SHA-256 `cf12c16d…2dce`, published in the bounty post). To pass, a claim
   had to beat the stock Qwen3.5 2B on the sealed set (36.8%).
4. **Blind read (the ranking).** Every claim over the gate was read blind. For each sealed question, the passages,
   the reference answer and every model's answer were shown under letters shuffled per question, with the stock 2B
   mixed in as an anchor. Answers were scored 0–10 and flagged for unsupported claims, wrong citations and unsafe
   first-aid steps. The graders were AI models, and each panel was graded twice with different shuffles; the two
   passes agreed closely (no answer differed by more than 2 points). Three panels were needed as claims were
   added; 401 was in all three and scored 8.14, 8.15 and 8.24. The stock 2B, also in all three, scored 5.10, 5.14
   and 5.45, so differences of a few tenths between claims in different panels are not meaningful.
5. **Requirements.** Each claim was checked against the post: base model of 4B parameters or fewer under Apache-2.0
   or MIT, GGUF at Q4_K_M or smaller, training script and a description of the training data for the submitted
   model, a dev score from the official script, and an open licence.
6. **Leaks.** Published training data was compared with the sealed and dev sets: same or reworded questions, shared
   passages and copied reference answers.
7. **Copying.** Every tensor of every claim file was hashed and compared across claims and with other public Field
   Atlas reader models on Hugging Face; answers were compared across claims; training scripts and model cards were
   compared line by line.

## Scores

Sealed and dev columns are the strict score's "correct" share. The blind column is the mean 0–10 score; claims in
the same panel were graded side by side. Time is the median per sealed answer on an Apple Silicon Mac, a relative
figure only.

| Claim | Model | Base | Sealed | Dev | Blind | Panel | Time | Outcome |
|---|---|---|---|---|---|---|---|---|
| **401** | lufiaq/fieldatlas-reader-qwen3.5-2b-gguf | Qwen3.5-2B | **86.8%** | 71.7% | 8.14 / 8.15 / 8.24 | A / B / C | 1.5 s | **Chosen** |
| 421 | VittorioNevashedelo/fieldatlas-reader-qwen3-4b | Qwen3-4B-Instruct-2507 | 85.3% | 83.3% | 8.46 / 8.62 | A / B | 2.2 s | Best blind read; see notes |
| 420 | matrixneoaiagent/fieldatlas-reader (train3 file) | Qwen3.5-2B | 85.3% | 76.7% | 8.23 / 8.34 | A / B | 1.1 s | Training script missing for this model |
| 419 | narias/fieldatlas-reader-soupk330b5 | Qwen3.5-4B | 83.8% | 78.3% | 8.16 | B | — | Level with 401; larger and slower |
| 408 | SAFWAAN/fieldatlas-reader-qwen3.5-2b | Qwen3.5-2B | 88.2% | 86.7% | 7.18 | A | 1.9 s | Wrong details in long answers |
| 422 | Ash-Eriga/fieldatlas-minicpm5-2b-gguf (v1) | MiniCPM5-2B | 86.8% | 86.7% | 7.32 | A | 2.9 s | Unsupported claims |
| 423 | Ash-Eriga/fieldatlas-minicpm5-2b-gguf (v2) | MiniCPM5-2B | 85.3% | 88.3% | 7.18 | A | 2.8 s | Unsupported claims |
| 415 | gitee.com/xydhw/fieldatlas-reader (base + LoRA) | Qwen3.5-2B | 70.6% | 61.7% | 6.68 | B | — | Passed the gate, behind the leaders |
| 410 | matrixneoaiagent/fieldatlas-reader (first file) | Qwen3.5-2B | 55.9% | 45.0% | 5.80 | B | — | Five-word answers; refuses often |
| 403 | Usman076/field-atlas-reader-qwen3-1.7b-q4km | Qwen3-1.7B | 45.6% | 40.0% | 5.58 | C | 0.7 s | Five-word answers; refuses often |
| 425 | ukhy89/field-atlas-reader-qwen3.5-2b | Qwen3.5-2B | 64.7% | 68.3% | 5.18 | B | — | Wrong citations in 27 answers |
| 417 | savysavy21/fieldatlas-reader | Qwen3.5-2B | 36.8% | 48.3% | — | — | — | Ties the stock 2B; does not beat it |
| 418 | — | — | — | — | — | — | — | No model file submitted |
| *stock* | Qwen3.5 2B, the app's default | | 36.8% | 36.7% | 5.10 / 5.14 / 5.45 | A / B / C | 1.8 s | Baseline |
| *stock* | Qwen3.5 4B, the app on 12 GB phones | | 57.4% | 66.7% | — | — | 5.4 s | Reference |

Times marked — come from runs on newer llama.cpp done two at a time on one machine, so they are not comparable with
the others. No claim gave an unsafe first-aid answer in the blind read.

The full figures for every claim (key facts, gaps admitted, false refusals, answer length) are in
[`bounty-45-results.json`](bounty-45-results.json).

## Why 401

- **Quality.** The top four in the blind read (421, 420, 419, 401) are within half a point of each other, and no
  head-to-head difference among them is statistically significant (sign tests on per-question scores; 421 against
  401: 26 wins to 16, p = 0.16). By the rules, that makes them close in quality, and speed breaks the tie.
- **Requirements.** 401 meets every line of the post. Among the others at the top:
  - 420's training script and data description in its repository describe an earlier run on SQuAD (the file
    submitted as claim 410), not the submitted train3 model, which its model card says was trained on another
    dataset with an added DPO round. The post asks for the training script of the submitted model.
  - 421's base model, Qwen3-4B-Instruct-2507, has 4.02 billion parameters, and 419's GGUF reports 4.2 billion,
    against a limit of 4B or fewer. Both are on or over the line.
- **Speed.** 401 is a 2B model and answered in a median 1.5 s on the test machine, against 2.2 s for 421. On a 6 GB
  phone a 4B model is several times slower than a 2B one.
- **Strict score.** 401 has the highest strict score of the four (86.8%).

## Notes on individual claims

- **408** had the highest strict score (88.2%). The strict score checks that the key facts and citations are present;
  it does not check extra sentences. In the blind read, 25 of 408's 68 answers were flagged for wrong details, for
  example dating Gutenberg's press to the 14th century where its passage says the 15th, and stating that meiosis does
  not happen in sperm and egg cells. In the same blind panel, 401 was better on 39 questions and 408 on 14, with 15
  ties (sign test p < 0.001). Where the strict score and the blind read disagree, the blind read decides.
  408's public training set of 9,497 examples, built from the app's own collections and search, was used by three
  other claims (415, 420, 421), and 408 was the only claim measured on a real phone with the app's llama.cpp.
- **422** tied 401 on the strict score (86.8%), reaching it on different questions. In the same blind panel 401
  scored 8.14 and 422 7.32; question by question 401 was better on 39, 422 on 16, with 13 ties (sign test
  p = 0.003), so the two are not close in quality and speed does not come into it. 422 often answers questions the
  sources do not cover by repeating related passages (it admitted 76% of such gaps, against 95% for 401), and its
  answers are long (median 119 words, against 48). 423, its v2, behaves the same way.
- **417** scored exactly the stock 2B's 36.8% on the sealed set. Its training data includes the 60 public dev
  answers, so its own dev score does not measure generalisation.
- **410, 415, 417, 419, 425** load only in newer llama.cpp. Using one of them in Field Atlas would need the app's
  llama.cpp updated first.
- **419** did not publish its training data and notes that per-row attribution for its later data mixes was not
  packaged. Its peak memory in its own phone test was 7.7 GiB, on a phone with more than 6 GB.

## Leak and copying checks

- **Training data.** The published training sets of 401, 408 (used by 415, 420 and 421) and 410 (SQuAD) contain no
  sealed or dev question, no reworded sealed question over the same passages, and no copied reference answer. 408's
  set shares some passages with 13 sealed questions, as expected when both are drawn from the same public
  collections; 420 and 421, both trained on it, score lower on those 13 questions than on the rest. 401's set contains one
  generic question that also appears in the sealed set ("what is the bitcoin price right now"), a question no saved
  source can answer. 403, 417, 419, 422, 423 and 425 did not publish all of their training data; none of their
  answers reproduces a sealed reference answer.
- **Weights.** No layer that a claim's training changed is identical to another author's. The tensors that do
  match across claims are ones the training left as they were in the base model (normalisation weights, fixed
  state-space constants, embeddings, and in 417 and 420 the state-space output projections), which match whenever
  two people convert the same base model with the same tools.
- **Answers and code.** Apart from refusals, no two claims by different authors share more than 4 identical answers
  out of 68 (422 and 423, two versions from one author, share 8). No training script or model card shares more
  than a small fraction of its lines with another author's.

## What this means for the app

On the sealed set, 401 answers 86.8% of questions correctly against 36.8% for the 2B the app ships to most phones,
and 57.4% for the 4B. It refuses fewer answerable questions (16%, against 34% and 63%) and writes shorter answers.
It was tested inside the app on an emulator on 4 December 2026 (downloaded and checked in Library, cited answers in
15 to 19 seconds) and is the default model from the next version; Qwen3.5 2B stays available, and phones that have it
keep it.

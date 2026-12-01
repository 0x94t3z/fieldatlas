# Answers run for the Elementary Algebra collection (issue #38)

This run was made on the first build, 0.1.0.

The 30 sealed test questions are in `elementary-algebra-questions.txt` in
this directory. Their SHA-256 is
`ae77d89b6ea62361bc11625ec6d526a1dc9c21885bd58c200c9d6c00f775faba`, the
hash posted on issue #38 after assignment and before the build started.
The questions file was copied into this repository byte-identical and the
hash was re-verified in place after copying.

Full per-question detail is in `elementary-algebra-answers.jsonl`: the
question, the expected answer, the answer given without the collection,
the answer given with the collection, the passages' document ids, and a
correct flag for each run.

## Scores

- Without the collection: **30/30 correct**
- With the collection: **30/30 correct**

Honest context for the identical scores: the answering agent is strong at
elementary algebra, so the from-memory run made no slips, and none have
been invented for the sake of a better story. All 30 expected answers were
produced by solving the problems independently first; the 17 computational
ones were additionally re-verified with exact fraction/integer arithmetic
(23 checks, all passed), and the 13 formula/method answers were checked
against the cited sections' own text. What the collection run adds is not
a higher score on these questions but grounding: every with-collection
answer is tied to the retrieved section that teaches it, cited by document
id in the JSONL.

## Method

Order of work, kept deliberately:

1. **Solve and answer from memory first.** All 30 expected answers and all
   30 without-collection answers were written to a separate working file
   before any retrieval query was run against the pack.
2. **Retrieve.** The built pack
   `openstax-elementary-algebra-0.1.0.fapack` (4,094,055 bytes, SHA-256
   `6f60d7da3aba63fc0b641e4b557a85e60bb68ba26e3c9c17aeb15d976e498f3a`,
   built 1 December 2026 from the pinned corpus SHA-256
   `6ee103f511b0baf5334370098d243bdb64d03e3589db072c60cb52ebb684fda2`)
   was unpacked and its `content.sqlite` queried directly. The pack's only
   index is the FTS5 virtual table

   ```sql
   CREATE VIRTUAL TABLE chunks_fts USING fts5(
     chunk_id UNINDEXED, document_id UNINDEXED, title,
     source UNINDEXED, text, tokenize='porter unicode61')
   ```

   (1,698 chunks over the 71 documents). Each question was queried with
   its key terms as an OR of words/phrases, ranked by the FTS5 bm25
   `rank`:

   ```sql
   SELECT chunk_id, document_id, title, rank
   FROM chunks_fts
   WHERE chunks_fts MATCH '<key terms>'
   ORDER BY rank
   LIMIT 40;
   ```

   The top 5 distinct `document_id`s per question were collected; the top
   chunks' `text` was then read from `chunks_fts` itself, and the
   with-collection answer was written from those passages. No grep over
   `corpus.jsonl` was used for retrieval. One question (Q6) also used a
   supplementary fraction-coefficients query, disclosed below.

   Primary queries (question: MATCH string):

   - Q1 `"order of operations" OR evaluate OR parentheses OR exponents`
   - Q2 `"order of operations" OR evaluate OR exponents`
   - Q3 `subtract OR integers OR negative OR opposite`
   - Q4 `"general strategy" OR solve OR linear OR equations`
   - Q5 `solve OR equation OR subtraction OR addition OR equality`
   - Q6 `solve OR equation OR fraction OR division`
   - Q7 `distance OR rate OR time OR formula`
   - Q8 `distance OR rate OR time OR uniform OR motion`
   - Q9 `pythagorean OR hypotenuse OR "right triangle"`
   - Q10 `slope OR rise OR run`
   - Q11 `"slope-intercept" OR slope OR intercept`
   - Q12 `slope OR "two points" OR rise`
   - Q13 `substitution OR system OR solve`
   - Q14 `elimination OR system OR solve`
   - Q15 `system OR elimination OR substitution`
   - Q16 `FOIL OR binomials OR multiply`
   - Q17 `add OR polynomials OR "like terms"`
   - Q18 `multiply OR monomials OR exponents`
   - Q19 `factor OR trinomial OR binomials`
   - Q20 `factor OR trinomial`
   - Q21 `"difference of squares" OR factor OR squares`
   - Q22 `"rational expressions" OR LCD OR "least common denominator"`
   - Q23 `simplify OR "rational expressions" OR factor`
   - Q24 `proportion OR proportions OR solve`
   - Q25 `"square root" OR simplify OR radicand`
   - Q26 `"square root" OR simplify OR perfect`
   - Q27 `radical OR "square root" OR solve`
   - Q28 `"quadratic formula" OR quadratic`
   - Q29 `"completing the square" OR quadratic OR "square root property"`
   - Q30 `"quadratic formula" OR solve OR quadratic`

## Retrieval quality

The section that teaches each question ranked #1 for 23 of 30 questions,
inside the top 3 for 27 of 30, and inside the top 5 for 29 of 30. A few
questions were near-direct hits: Q12's passage works the slope between
the points (2, 3) and (7, 6) itself, sharing Q12's first point; Q8's
section opens with the readiness question "Find the distance travelled
by a car going 70 miles per hour for 3 hours" (210 miles), the same
shape as Q8; Q9's passage states the Pythagorean Theorem and works the
3-4-5 triangle; Q17's passage works "Find the sum:
(7x^2-4x+5)+(x^2-7x+3)" as its example; Q26's passage works
√50 = 5√2 by the same product-property steps.

Exceptions and near misses, honestly noted:

- **Q6 (y/4 + 3 = 11) is the one clear retrieval miss.** The primary
  query's top 5 were fraction/decimal and rational-expression sections
  (Visualize Fractions, Decimals, Multiply and Divide Rational
  Expressions, Divide Square Roots, and one more), and the teaching
  section — Solve Equations with Fractions or Decimals
  (`openstax-elementary-algebra-m82468`) — did not appear at all. A
  supplementary query (`"fraction coefficients" OR "solve equations" OR
  coefficients`) ranked it #1, and its passage works (1/6)y − 1/3 = 5/6
  by the same fraction-coefficients strategy. The with-collection answer
  cites that document; the supplementary step is disclosed here rather
  than hidden.
- **Q7**: the uniform-motion section (`openstax-elementary-algebra-m82477`)
  ranked #3, but the #1 hit (`openstax-elementary-algebra-m82469`, Solve
  a Formula for a Specific Variable) states d = rt verbatim in its
  "Use the Distance, Rate, and Time Formula" passage. Both are cited.
- **Q15**: the substitution section (`openstax-elementary-algebra-m82494`)
  ranked #5; the elimination section
  (`openstax-elementary-algebra-m82495`) ranked #1 and grounds the
  answer — adding x + y = 10 and x − y = 4 eliminates y directly.
- **Q19/Q20**: Factor Trinomials of the Form x²+bx+c
  (`openstax-elementary-algebra-m82566`) ranked #4 and #3. The retrieved
  ax²+bx+c passages (`openstax-elementary-algebra-m82527`) state the
  x²+bx+c strategy themselves ("Undo FOIL (x )(x )", and the
  m·n = ac / m + n = b conditions), so both documents are cited.
- **Q23**: Simplify Rational Expressions
  (`openstax-elementary-algebra-m82532`) ranked #2 behind Add and
  Subtract Rational Expressions with Unlike Denominators; its
  factor-and-divide-out steps ground the answer.
- **Q25**: Simplify Square Roots (`openstax-elementary-algebra-m82546`)
  ranked #2 behind Divide Square Roots
  (`openstax-elementary-algebra-m82550`); its Key Concepts carry the
  product-property steps the answer follows.

## Formula questions and the #32 caveat

The maintainer's acceptance note on #37 warned that formula questions in
textbook collections can come back with no passage until #32 is fixed.
#32 is closed and its fix is in the current code (commit `45bf0a7`).
What this run observed, stated plainly: querying the pack's FTS index
directly (the same method as the #26 run), every one of the 13
formula/method questions retrieved its formula-bearing passage — d = rt
stated verbatim (Q7), m = rise/run (Q10), y = mx + b (Q11), the
Quadratic Formula in the section's Key Concepts (Q28, Q30), a² + b² = c²
(Q9), and the FOIL, LCD, product-property, and completing-the-square
steps (Q16, Q22, Q25/Q26, Q29). No formula question returned without
its passage in this run. This run exercised the pack's index directly,
not the app's passage-keeping layer, so it shows the formulas are
present and findable in the pack; it does not by itself prove the
app-side behaviour, and nothing here contradicts the #32 fix.

# Release audit

Updated 7 December 2026. **Owner approved v1.2.0, v1.2.1, v1.3.0, v1.4.0, v1.4.1, v1.4.2, v1.4.3, v1.4.4, v1.4.5, v1.4.6, v1.4.7, v1.4.8, v1.4.9, v1.4.10, v1.4.11, v1.5.0 and v1.5.1 as public releases (not prereleases). That is a publication decision, not a claim that the quality gates below have passed.** Remaining quality and verification gaps below still apply. This is the single maintained readiness document. Historical release evidence remains in Git history and published release tags.

## v1.5.1 release (7 December 2026)

Published on 7 December 2026 at 06:10 UTC as [v1.5.1](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.5.1),
not a prerelease and marked latest, with `fieldatlas.apk` and `fieldatlas.apk.sha256` attached. The tag is on
`2548ca6`, which adds the release notes to `b07be51`, the commit the APK was built from with a clean working tree
apart from the llama.cpp submodule (the pinned commit plus the committed patch and nothing else); `017d67d` between
them changes one Python test. Version 1.5.1 (36), 103,786,685 bytes, SHA-256
`767f4e33ab144f8f67090619dad6992b3d1c93e3d628e850a7e894da8c65e056`, signed with the public release certificate
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`); hashed before upload, from the uploaded copy
of the draft and from its public link, all match. `catalog-2.json` lists 1.5.1 as the app update, so 1.5.0 is
offered it.

Changes from 1.5.0 build 35: questions about getting water ready show the water guide without an emergency call line
(`6fbb13a`); someone ill after drinking, or stranded without water, keeps it. The bundled catalogs list the rebuilt
travel guides (`2026.12.07-leviathan`) and their search by meaning add-on (`2026.12.07`) (`3912094`), built with the
template fix in `9b12390`. Checks before signing: 1,935 unit tests and lint (no errors), the offline packaging audit,
and the four Python suites. On the emulator, 1.5.1 was installed over build 35 with its data kept; the water question
showed the guide with no call line and a child ill after drinking stream water showed the call line. Not checked on a
phone.

## v1.5.0 release (5 December 2026)

Published on 4 December 2026 at 21:24 UTC as [v1.5.0](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.5.0),
not a prerelease and marked latest, with `fieldatlas.apk` and `fieldatlas.apk.sha256` attached.

The APK attached now is build 35, which replaced build 34 on 5 December 2026 at about 23:55 UTC. The tag was moved
from `fc11e74` to `98424c6`, the commit build 35 was built from with a clean working tree apart from the llama.cpp
submodule (the pinned commit plus the committed patch and nothing else). Version 1.5.0 (35), 103,785,905 bytes, SHA-256
`0be7300bd79e76f0de71bd5c7cfeb4cc6194faf04b9961667ec47029090353d9`, signed with the public release certificate
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`); hashed before upload, from the uploaded copy
and from its public link, all match. The new file was uploaded under a temporary name and renamed after the old one
was deleted, so the download link was never missing. `catalog-2.json` lists build 35 as the app update, so builds 33
and 34 are offered it. Build 34 (103,763,041 bytes, SHA-256
`c7ae5a6ed5854d17e71164722bbeb972eee5afe28f2d5e966b97995cbf9ddfa5`, from `fc11e74`) had been downloaded 33 times by
GitHub's count, some of them by the release checks. Build 33 (103,762,577 bytes, SHA-256
`6eca4e645ae1a9e08dd2ed9e980dd5e6d8735536ab7f0814001f4e91cdffc1fc`, from `ddb7d85`) was replaced by build 34 on
4 December.

Build 35 follows an independent audit of build 34 and a test on a real phone. Stop reaches a model still reading the
question (`1aae2ca`); model load time is left out of the 5 and 15 minute limits and the reading speed (`590d58c`);
ordinary questions stay out of the place listing route and the note check is tighter (`9f57b10`); the recommended
model stays chosen and an invalid update entry is dropped (`0741c49`). Everyday health questions are no longer told to
call an emergency number (`e3cf1c8`); home tests the model made up are removed from unsourced health answers
(`e26cee0`); the phone stays awake while an answer is written (`d5a59f4`). On phones that freeze apps off screen, the
line under an answer in progress says to keep the app open (`3a5d1f1`), and the app asks once for permission to show
notifications (`cdf2a74`). The JVM unit tests (1,935, 56 skipped), lint and the Python checks passed; the exact APK
passed the offline packaging audit, native alignment and `zipalign -c -P 16 4`, and was installed on the 12 GB
emulator over build 34 with its data kept and answered a cited question. A test build of the same code ran on a 4 GB
Android 16 phone with the reader and travel guides imported from files.

Built from a tester's report of 3 and 4 December, in which a question about restaurants in a small town was still
being answered after 73 minutes and Stop did nothing. Place questions, including ones that name a cuisine or a food,
are answered from the saved listings without the model (`10e3b6a`, `313391b`); a reader model adds a short note
after the list, each sentence checked against the listing of the place it names (`0434098`, `e415224`, `1673c90`,
`4d6555e`). Stop and the no-progress guard are heard inside each native decode step (`598b42b`). A run with no word
of its answer after 5 minutes is stopped and shows the closest passage; one still writing after 15 minutes keeps
what it wrote, marked unfinished (`47bc976`). The model loads when a question needs it; sources shown while
working open the passage; a phone still on Gemma 4 26B moves to an offered model it has (`10e3b6a`). The reader
bounty's winner is recommended on every phone (`10e3b6a`, `55ea0ec`). New collection: Mathematics: Elementary algebra
(`018ba52`); textbook passages are kept out of answers to questions that are not about maths (`737bbab`).

What was reviewed and cut before release: the reader's notes were read against their listings on 36 place
questions in three runs. The first reading found a restaurant given its neighbour's address, a place with vegan
options called a vegan restaurant, a misspelled street and two broken fragments; the checks were tightened until
none of the 71 notes shown had such a mistake. A food rule that made "where to eat in Tromsø" a listing lookup was
narrowed. The published Qwen3.5 0.8B was measured on the sealed reader set (22.1% correct against 86.8%) and is not
offered. The app's copy rules caught two progress labels using a banned word; they were reworded.

Known limits: tested on one real phone only briefly (4 GB, Android 16): the reader's first answer took 2 minutes 38
seconds while the model loaded and later ones about 45 seconds, and that phone froze the app a few seconds after it
left the screen whatever the app did. The 5 and 15 minute limits were seen only with shortened limits in a test build. No model too large for its phone was run, so the fixes for Stop and
the 73-minute answer are shown by tests and on the emulator. Places are found by words and tags, not by meaning.
1.4.11 has no update check, so its users update by downloading the APK.

Before building: the JVM unit tests (1,912, 56 skipped) and lint passed. The offline packaging audit, native alignment
and `zipalign -c -P 16 4` passed on the exact APK, which was installed on the 12 GB Android emulator over 1.4.11 with
its data kept: place questions answered in about a second with checked notes, Stop ended a run in about a second,
the new collection downloaded from its hosted file and was cited in an answer. The desktop harness gave the same 64
answers before and after the time limit. The Python suites passed: scripts (78), packtool (12), benchmarks (10) and
tools (365, 15 skipped); the website tests (65) passed.

## v1.4.11 release (26 November 2026)

Published on 26 November 2026 at 09:28 UTC as [v1.4.11](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.11),
not a prerelease and marked latest, tag on `48f4202`, with `fieldatlas.apk` and `fieldatlas.apk.sha256` attached.
The APK was built from `b0250c7` in the working tree, whose llama.cpp submodule was the pinned commit plus the
committed patch and nothing else; the commits after `b0250c7` change only the README, the release notes, the website
and the install guide. Version 1.4.11 (32), 103,679,141 bytes, SHA-256
`de092fd45108fa78a366aefba428c9e8a29f79683c900876407d5a79dbf33c91`, signed with the public release certificate
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It was hashed before upload, from the draft
and again from its public link without signing in; all match.

A small release for the Mathematics: Prealgebra collection. A "how do I" question now keeps a textbook section whose
title names the task (`4676943`, `97576a1`); before, the relevance check dropped every passage of the book for such a
question. Formulas saved as LaTeX are written out as text in source cards, quotes, the source sheet and the full
source (`f6d0281`, `6af2e6b`, `cd1c0c1`), and an answer shows the bar over a repeating decimal (`c51892e`). The
built-in list of collections now holds Practical skills and Mathematics: Prealgebra, offered through Refresh since
14 November.

What was reviewed and cut before release: independent reviewers read the change in two rounds. The first found that
the textbook rule let unrelated Encyclopedia passages through and that writing formulas out damaged text that is not
maths (a name ending in dollar signs, prices, code, spreadsheet formulas), took verbatim quotes of such text out of
their citation, and changed the raw view of recognised text. The rule now applies to textbook collections only and
leaves the Encyclopedia with the passages it kept in 1.4.10; text is rewritten only where it holds a LaTeX command;
the raw view is shown as read. A repair of sums written out in an answer was built and removed: reviewers found it
changed correct answers.

Known limits: the larger model still answers "how do I add decimals" from its own knowledge on a 12 GB device, with
the textbook passages listed under it as found and not used; a model can add wrongly (17.00 for 4.39 + 12.6) and the
app does not correct it; about 200 of the 1,313 Prealgebra passages hold plain numbers between dollar signs with no
LaTeX command and are shown as saved.

Before building: the JVM unit tests (1,851, 56 skipped) and lint passed. The offline packaging audit, native alignment
and `zipalign -c -P 16 4` passed on the exact APK, which was installed on the 12 GB Android emulator over 1.4.10 with
its data kept. With the larger model it answered "How do I add decimals" from its own knowledge and listed Prealgebra
passages with their formulas written out. With the smaller model it answered the same question from two cited
Prealgebra passages, opened the CPR guide in under a second for a collapse, and answered an ordinary Encyclopedia
question with three cited sources. The Python suites passed at the release commit: scripts (78), packtool (12),
benchmarks (10) and tools (337, 15 skipped); the website tests (65) passed. Not tested on a real phone.

## v1.4.10 release (11 November 2026)

Published on 11 November 2026 at 02:47 UTC as [v1.4.10](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.10),
not a prerelease and marked latest, tag on `3197493`, with `fieldatlas.apk` and `fieldatlas.apk.sha256` attached.
The APK was built from `3b44eac` in the working tree, whose llama.cpp submodule was the pinned commit plus the
committed patch and nothing else; the commits after `3b44eac` change only the README, the release notes, the website
and the install guide. Version 1.4.10 (31), 103,674,781 bytes, SHA-256
`98a0355f2c546161b0b767c3f245a5056bb46ff06b0c09950c8d9bdfde7477b5`, signed with the public release certificate
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It was hashed before upload, from the draft
and again from its public link without signing in; all match.

A small safety release (`ad63096`): a bundled model of 66 KB reads whether a message is about someone in trouble now,
and when the keyword rules pass such a message over, the answer opens with the call line. The answer under the line,
the routes and the guides are those of 1.4.9. On a fresh check of 170 messages, urgent messages whose answer opened
with no call line went from 18 of 80 to 1 of 80, and 2 of 90 messages that are not urgent were given the line. Across
7,276 messages answered by the app's own code with and without the model, every answer was the same or the same with
the line above it. `55f7213` adds an answer path for a model trained to read passages; no model the app offers uses
it.

What was reviewed and cut before release: independent reviewers read the change in five rounds. The first design also
sent such a message to the emergency reply in place of its answer and dropped a rule match the model scored very low;
both were removed, the first because the model reads ordinary trouble ("I lost my passport while travelling in
Bangkok") as an emergency, the second because it scored "My friend Chad is hurt badly. What is the ambulance number?"
at 0.09. A calculator for everyday sums written in plain words was also built and removed: reviewers found confident
wrong answers (a bill split "between me and 3 friends"). The model's notes are in
`tools/emergency-classifier/README.md`.

Known limits: the answer under the line is as weak as before (for a baby in a hot locked car the smaller model quotes
an unrelated passage); 21 of 38 ordinary-trouble messages a reviewer wrote get the line; one urgent message of the
fresh check, read as a place question, still gets none.

Before building: the JVM unit tests (1,839) and lint passed. The offline packaging audit, native alignment and
`zipalign -c -P 16 4` passed on the exact APK, which was installed on the 12 GB Android emulator over the build
before it, with its data kept, and answered a greeting and a collapse (the CPR guide) as expected. A build of the same source (it differs from the published APK only in the file that records the commit)
was asked in the app with both models: the hot-car message and the lost passport opened with the line above their
answers, a collapse opened the CPR guide in under a second, and an ordinary fact and a greeting got no line. The
Python suites passed at the release commit: scripts (78), packtool
(12), benchmarks (10) and tools (273, 12 skipped); the website tests (27) passed. Not tested on a real phone.

## v1.4.9 release (6 November 2026)

Published on 6 November 2026 at 02:06 UTC as [v1.4.9](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.9),
not a prerelease and marked latest, tag on `38d29a6`, with `fieldatlas.apk` and `fieldatlas.apk.sha256` attached.
The APK was built from `0136e9d` in the working tree, whose llama.cpp submodule was the pinned commit plus the
committed patch and nothing else; the commits after `0136e9d` change only the README, the release notes, the website
and the install guide. Version 1.4.9 (30), 103,616,596 bytes, SHA-256
`0e84f8e383b61667e00877ca16bf0be47734afa4372664316dd524fdb6f7c803`, signed with the public release certificate
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It was hashed before upload and again from its
public link without signing in; both match.

A safety release: emergency questions from issues #14 to #19 open the right first-aid guide (pull request #23 with
`2c888cb`, and `54fed7e` for someone who fell in cold water). The rules that rule a guide out also bind the question
classifier. Our labelled set of 320 emergency questions: 233 open a right guide (232 on 1.4.8), none opens a guide
marked unsafe for the question, and the 13 wordings from the reports go from 0 to 13 right.

Before building: the JVM unit tests (1,817) passed. The offline packaging audit, native alignment and
`zipalign -c -P 16 4` passed on the exact APK, which was installed over 1.4.8 on the 12 GB Android emulator with its
data kept, and the 13 report wordings were asked in the app: each showed the call line and the right guide. The
Python suites passed at the release commit: scripts (78), packtool (12), benchmarks (10) and tools (266, 12 skipped).
Not tested on a real phone.

## v1.4.8 release (3 November 2026)

Published on 3 November 2026 at 13:02 UTC as [v1.4.8](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.8),
not a prerelease and marked latest, tag on `d244b1d`, with `fieldatlas.apk` and `fieldatlas.apk.sha256` attached.
The APK was built from `54e8d86` in a clean clone with the pinned llama.cpp and its committed patch; `d244b1d` only
updates the install guide. Version 1.4.8 (29), 103,606,084 bytes, SHA-256
`fe43dd66df71f1c299546378231512ed6ec7983343354a6f0d4e9f4aa2b27f2c`, signed with the public release certificate
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It was hashed before upload and again from its
public link without signing in; both match.

Search by meaning for the Encyclopedia, travel guides and Biology: 1.4.8 reads `catalog-2.json`, which adds three
meaning packs (`encyclopedia-meaning`, `wikivoyage-guides-meaning`, `biology-meaning`, version 2026.11.03, hosted at
Hugging Face commit `835614ae`, sizes and SHA-256 checked from their public links) to everything `catalog.json`
lists; Library offers each only with the exact collection edition it was built for. The first card can be the
closest passage in meaning and stays while the answer is written. `catalog.json`, which 1.4.7 and earlier read, is
unchanged.

Before building: the JVM unit tests (1,809) and release lint passed in the clean clone; the offline packaging audit,
native alignment and `zipalign -c -P 16 4` passed on the exact APK, which was installed on the 12 GB Android emulator
and showed 1.4.8. The Python suites passed at the release commit: scripts (78), packtool (12), benchmarks (10) and
tools (262, 12 skipped). On the emulator, the median search time of ten everyday questions was 2.3 s without the
meaning packs and 2.5 s with all three. Not tested on a real phone.

## v1.4.7 release (2 November 2026)

Published on 2 November 2026 at 20:40 UTC as [v1.4.7](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.7),
not a prerelease and marked latest, tag on `fa769f7`, with `fieldatlas.apk` and `fieldatlas.apk.sha256` attached.
The APK was built from `fa769f7` in a clean clone with the pinned llama.cpp and its committed patch: version 1.4.7
(28), 103,587,835 bytes, SHA-256 `90f46701b3abaddf17994bf4a8c54618539229a4da3f2d4349d0100b489c1a4c`, signed with
the public release certificate (`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It was hashed
before upload and again from its public link without signing in; both match.

A speed and safety update: the article a question names is shown within about a second with the answering sentence
marked; Qwen3.5 2B is recommended below 12 GB of memory; choking, carbon monoxide, eye and chemical burn messages open
their guides; place lists are one numbered list with whether each place is open now; and the catalog offers
Encyclopedia: search by meaning (`encyclopedia-index` 2026.11.02-leviathan, hosted at Hugging Face commit
`192878b4`, size and SHA-256 checked there).

Before building: the JVM unit tests and release lint passed in the clean clone; the offline packaging audit, native
alignment and `zipalign -c -P 16 4` passed on the exact APK, which was installed on the 12 GB Android emulator and
showed 1.4.7. Of the Python suites, packtool (12), benchmarks (10) and tools (262, 12 skipped) passed at the release
commit; the scripts suite (78) failed one product-copy check, which read the `!=` of a condition written inside a
message string as an exclamation mark. The message itself has none; the condition was moved out of the string after
the release, with no change in behaviour. Not tested on a real phone.

## v1.4.6 release (2 November 2026)

Published on 2 November 2026 at 13:39 UTC as [v1.4.6](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.6),
not a prerelease and marked latest, tag on `b72b9b0` (the commit that points the website at it), with
`fieldatlas.apk` and `fieldatlas.apk.sha256` attached. The APK was built from `c705f56` in a clean clone with
the pinned llama.cpp (`60081bb2b`) and its committed patch: version 1.4.6 (27), 103,562,123 bytes, SHA-256
`ef502b1c514fc3e99a22d8d20c627a2ad369d8bbbb27e407599146bf21de8499`, signed with the public release certificate
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It was hashed before upload and again from
its public link without signing in; both match. No app code changed between `c705f56` and the tag.

A safety and accuracy update. Cleaning-product fumes breathed in now, and a small object put in the mouth and now
gone, open the poisoning guide (reported in #8 and #9); on a sealed set of 60 new routing messages, right routes went
from 24 to 34 and routes that would be wrong to follow from 3 to 1, and of 2,438 earlier test messages only the two
reported ones changed route. With Qwen3.5 4B, name-origin and winner questions read the saved encyclopedia, a year's
event is found by its article, dates are kept to the precision of the passage and citations only where the passage
states the figures; on a sealed set of 60 new fact questions, the 12 answers that changed were rated good 5 times
against once (two blind grading rounds), with wrong facts per answer down from 3.04 to 1.67. Three later changes (the
part of a long note that holds the asked words, a note cut mid-word read on into its next chunk, and "The" kept in a
name) were checked on four reported questions only. A long question is cut at three lines with Show full question.
Before building: the JVM unit tests (1,788) and release lint passed in the clean clone; the four Python suites passed
at the release commit (scripts 78, tools 262 with 12 skipped, packtool 12, benchmarks 10); the offline packaging audit,
native alignment and `zipalign -c -P 16 4` passed on the exact APK; the on-device pattern tests (11) passed on the
12 GB Android emulator. The website tests passed except one phone-menu test that also fails on the 1.4.5 site and is
unrelated to this release. On that emulator in airplane mode the exact APK installed over a 1.4.6 preview (itself over
1.4.5) with its data, and its More screen showed 1.4.6; the preview builds of the same code opened the poisoning guide
for both reported messages in under a second, answered 304 for the 2016 electoral votes and gave the 2001 regional
release months for The Strokes' first album.

Not checked: no real phone ran this build (the owner chose emulator-only checks).

## v1.4.5 release (1 November 2026)

Published on 1 November 2026 at 21:17 UTC as [v1.4.5](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.5),
not a prerelease and marked latest, tag on `3e43dcc` (the commit that points the website at it), with
`fieldatlas.apk` and `fieldatlas.apk.sha256` attached. The APK was built from `9e85ee7` in a clean clone with
the pinned llama.cpp (`60081bb2b`) and its committed patch: version 1.4.5 (26), 103,542,875 bytes, SHA-256
`492e5e186ac6b8d60cffe75ab21e848b703c691b92608538ef20a79e66b2042f`, signed with the public release certificate
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It was hashed before upload and again from
its public link without signing in; both match.

A safety update: a bundled classifier (`classifier.bin`, 1,737,789 bytes) opens a guide for first-aid messages the
keyword rules missed, never the drinking-water or signalling guides; on a sealed set of 160 new messages the
emergencies left without a guide fell from 33 to 16 of 120, with no guide that would be wrong to follow and one more
non-emergency given a guide (7 of 40). A follow-up with its own subject after an emergency is now read on its own
instead of together with the emergency, Library warns about imported models over 6.6 GB or 45% of memory, and long
answers have a jump-to-end button. Before building: the JVM unit tests and release lint passed in the clean clone;
the four Python suites passed at the release commit (scripts 78, tools 262 with 12 skipped, packtool 12, benchmarks
10); the website tests passed (25, and 25 against the live site); the offline packaging audit, native alignment and
`zipalign -c -P 16 4` passed on the exact APK. On the 12 GB Android emulator in airplane mode the exact APK installed
over an earlier 1.4.5 candidate (itself installed over 1.4.4) with its data; a stroke message and a hot-car message the
1.4.4 rules missed opened the stroke and heat guides in under a second (on that candidate, with the same classifier),
the jump-to-end button showed on a long guide and scrolled to its end, and a supplement question asked as a follow-up
to the hot-car guide was read on its own and answered by Qwen3.5 4B instead of with the no-guide first-aid reply.

Not checked: no real phone ran this build (the owner chose emulator-only checks). A tester's report of the same
emergency reply on a 16 GB phone followed voice input; whether 1.4.5 fixes that case is not yet known.

## v1.4.4 release (1 November 2026)

Published on 1 November 2026 at 16:25 UTC as [v1.4.4](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.4),
not a prerelease and marked latest, tag on `a3e59e9` (the commit that points the website at it), with
`fieldatlas.apk` and `fieldatlas.apk.sha256` attached. The APK was built from `6f9f996` in a clean clone with
the pinned llama.cpp (`60081bb2b`) and its committed patch, the same diff as the working tree: version 1.4.4 (25),
102,765,246 bytes, SHA-256 `0972961c8545aad324c58dbff5dc26a855f763db1a14e01c62813b57d127f51a`, signed with the
public release certificate (`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It was hashed
before upload and again from its public link without signing in; both match.

A speed update: the best saved passage found so far shows while an answer is researched, greetings and
thanks are answered at once without search or the model, an answer with no progress for 3 minutes stops
with a message (the patch adds a stop between prompt batches, so Stop also ends prompt reading at once),
and the page names the lookup step. Answers themselves are unchanged. Before building: the JVM unit tests
and release lint passed in the clean clone; the four Python suites passed (scripts 78, tools 262, packtool
12, benchmarks 10); the website tests passed (25); the offline packaging audit, native alignment and
`zipalign -c -P 16 4` passed on the exact APK. On the 12 GB Android emulator in airplane mode the exact APK
installed over 1.4.3 with its data, and showed the instant greeting, the best-match card while Qwen3.5 4B
read its passages, and the severe bleeding guide in under a second. Small talk matched none of 4,542 earlier
test questions.

Not checked: no real phone ran this build (the owner chose emulator-only checks), the stall guard was tested
with a simulated engine rather than a real stuck model, and the timings in the release notes are from the
emulator, which runs faster than a phone.

## v1.4.3 release (1 November 2026)

Published on 1 November 2026 at 10:09 UTC as [v1.4.3](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.3),
not a prerelease and marked latest, tag on `5195791` (the commit that points the website at it), with
`fieldatlas.apk` and `fieldatlas.apk.sha256` attached. The APK was built from `0a77c80` in a clean clone with
the pinned llama.cpp (`60081bb2b`) and its committed patch, the same diff as the working tree: version 1.4.3 (24),
102,754,182 bytes, SHA-256 `22af65c85947f80833a3df237f179cc4275082d776397236d6c7a04ca550ddcd`, signed with the
public release certificate (`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It was hashed
after upload while the release was a draft and again from its public link without signing in; both match.

A safety update: severe bleeding and electric shocks open their guides as people describe them, a CDC
electric shock guide is added (52 guides, the other 51 unchanged byte for byte), the reply when no guide
fits starts with the first step cited to its guide, and Gemma 4 26B is no longer offered (it gave no answer
in over 50 minutes on a 16 GB phone). Before building: the JVM unit tests and release lint passed in the
clean clone; the four Python suites passed (scripts 78, tools 262, packtool 12, benchmarks 10); the website
tests passed (22); the offline packaging audit, native alignment and `zipalign -c -P 16 4` passed on the
exact APK. On a fresh 12 GB Android 15 emulator in airplane mode the exact APK installed, imported Qwen3.5 2B
from its file, and opened the severe bleeding and electric shock guides and the no-guide reply as described
in the release notes; the guide matcher's own tests ran on Android's regex engine (5 of 5).

Not checked: no real phone ran this build (the owner chose emulator-only checks for this release), and the
routing measurement (59 against 37 of 90 labelled messages) is our own, on the guide matcher alone.

## v1.4.2 release (25 October 2026)

Published on 25 October 2026 at 06:19 UTC as [v1.4.2](https://github.com/0x94t3z/fieldatlas/releases/tag/v1.4.2),
not a prerelease and marked latest, with `fieldatlas.apk` and `fieldatlas.apk.sha256` attached: build 21
below, hashed after upload while the release was a draft and again from its public link (102,548,359
bytes, the SHA-256 below). The same day its two files were replaced, at 15:08 UTC by build 22 and at
21:07 UTC by build 23, and the tag moved from `d391e82` to `a6e0882`, the commit that shortened the
release notes and kept the full notes in
[field-atlas-1.4.2-details.md](../releases/field-atlas-1.4.2-details.md). Each replacement was uploaded
under a temporary name and downloaded back and hashed before the old files were removed. Build 23 was then
downloaded from its public link without signing in: 102,561,155 bytes, SHA-256
`16ef7d8bcced0812c91dc408f69ed2547b0beb359b21b7479912bde19471998a`, version 1.4.2 (23), signed with the
public release certificate, the same SHA-256 the attached `.sha256` file gives.

**Build 23.** Later the same day the APK was rebuilt to replace the build 21 file below before judging,
first as build 22 (`9f9fec3`, SHA-256 `ae0290ce…`, attached from 15:08 UTC) and then as build 23: a clean
clone at `3955e2b`, with `third_party/llama.cpp` at `60081bb2b` and the same patch applied, gave version
1.4.2 (23), 102,561,155 bytes, SHA-256 `16ef7d8bcced0812c91dc408f69ed2547b0beb359b21b7479912bde19471998a`,
with the public release certificate. It keeps sent files with their question and its follow-ups (one label
under the question names them), keeps the follow-up box above the keyboard, shows a natural-voice download
that fails at once as failed, and reopens a History topic on its latest answer when two answers share a
millisecond. Release lint reported 0 errors; of 1,755 JVM tests 1,699 passed and 56 opt-in tests were
skipped, none failed; the script, pack-tool, benchmark, tool and website build tests passed, and the
starter pack rebuilt byte-identical. On a 4 GB Android 13 emulator shaped like the Redmi 13C, 149 of 152
instrumented tests passed and the 3 opt-in network tests were skipped; the keyboard tests cover both the
Android 13 and 14 window and the edge-to-edge window of Android 15 and newer. The public-key APK was
installed over build 22 (and a local preview of the label) with the data kept and answered questions and follow-ups from attached files, and
from the collections, offline. See [verification](../verification.md).

**Build 21.** Built from a clean clone at `eb7ab5a` (app source `3825c7d`), with
`third_party/llama.cpp` at `60081bb2b` and `scripts/patches/ai-chat-generation-fixes.patch` applied:
version 1.4.2 (21), 102,548,359 bytes, SHA-256
`1055187374b035194b96115d2ac34781ae9b2d6bd4d83ba5e868d71ae12e75a7`. The certificate matches the public
release certificate (`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). It differs from
the previous candidate (`5c02cc26…`, from `e854703`) only in two screen-reader labels: Library's
download button and a place's address copy button. Release lint reported 0 errors. Of 1,737 JVM tests,
56 opt-in tests were skipped, 1,680 passed and 1 failed: its expected time for 9 am in London in South
Korea holds only during British summer time, which ended on 25 October, the day of the run. With that
test moved to fixed days on both sides of the change (`47b6669`, tests only; the APK is unchanged), the
JVM tests ran again: 1,738, of which 1,682 passed and 56 were skipped, none failed. 78 script,
12 pack-tool, 10 benchmark and 262 tool tests passed; two clean builds of the starter pack were
byte-identical; the website's 22 browser tests and 6 build tests passed. The 144 instrumented tests ran
on the 12 GB emulator in airplane mode: 141 passed, 3 opt-in network tests were skipped, none failed.
The offline packaging audit (`verify_offline.sh`) passed, the APK is 16 KB-aligned (`zipalign -c -P
16`), and all 25 native libraries pass `check_native_alignment.py`. All 17 files the app can download
(3 models, 7 collections, the 7 voice files) resolved at their pinned revisions: 16 by Hugging Face's
recorded size and SHA-256, a metadata check, and the four smallest voice files, `tts.json` among them,
by a full download matching the app's SHA-256.

On a fresh 4 GB Android 15 emulator with no Google packages, the previous candidate's public-key APK
was set up only through the app: Qwen3.5 2B and the Cryptography & Ethereum collection were downloaded
from Hugging Face, paused, resumed and verified, and their installed files match the pinned SHA-256
values. In airplane mode the 2B answered a question about EIP-4844 with a citation. Build 21 was then
installed over it with the data kept: Library's new labels show, and the 2B answered a question about
ML-KEM offline, citing four passages. Phone checks used local-test builds of the 24 October code; the
Redmi 13C then carried the previous candidate's local-test build, and no public-key APK was installed on a
phone. On 26 October the Redmi was updated with data kept to build 23 signed with the local test key (`bafe5a05…`, the same files as the release build apart from the signature) and opened; no questions have been asked of build 23 on the phone. See [verification](../verification.md) for what was run and
[How Field Atlas 1.4.2 was tested](../testing-1.4.2.md) for the results and the known limits.

## v1.4.1 release handoff (15 October 2026)

### Public artifact verification

Built the optimized public-key APK from the source of `2a2011a` (app code as of `b3ef684` with the
version raised): version 1.4.1 (20), 73,164,251 bytes, SHA-256
`bca52edf4830ee3c853c9175f921556a2e7388c5316bd6fd61db0fadc052aff0`. The certificate matches the
existing public release certificate (`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`).
Release build and release lint passed (0 errors); 1,387 JVM tests ran with none failing (56 opt-in
tests skipped); 78 script, 12 pack-tool, 10 benchmark and 256 tool tests passed; the website's 25
browser tests passed. The offline packaging audit (`verify_offline.sh`) passed, the APK is 16
KB-aligned (`zipalign -c -P 16`), and all 23 native libraries pass `check_native_alignment.py`. The
answer-text tests that use new regular expressions also ran on the Redmi 13C's own runtime.

Collections are not attached to this release. The catalog downloads each one from Hugging Face at a
pinned revision, and each public copy was downloaded and hashed in full before the catalog pointed
to it ([DATASETS.md](../../DATASETS.md#collections-the-app-offers)). The knowledge releases on GitHub
are retired; their build inputs are kept on Hugging Face.

Phone checks used a locally signed build of the same app code on a Redmi 13C (Android 13), installed
over earlier builds with its data kept; the public-key APK was not installed on a phone. The five
new collection versions were imported through Library, the earlier versions deleted in the app, and
questions answered in airplane mode.

### Answer quality

On 60 fresh questions written after the release (set 9), graded blind twice against a frontier
model's web-researched answers, the published 1.4.1 build reaches 29% of the reference with Qwen3.5
2B (0.67 factual errors per answer). On the same questions 1.4.0 reaches 28.6% (34% on its earlier
set 6). The bounty's bar is not met
([evaluation](../evaluation.md#141-release-build-on-fresh-questions-october-15),
[results](../fieldtest/results-1.4.1/heldout9.jsonl)). Also for 1.4.1, 20 new questions asked in
the installed app on the Redmi and graded blind scored 4.65 of
10 with Qwen3.5 2B, and retrieval found the right article as often as before with Leviathan in every
collection ([evaluation](../evaluation.md#141-on-the-phone-answers-speed-tokens-and-failures-october-14-15),
[results](../fieldtest/results-1.4.1/)).

## v1.4.0 release handoff (13 October 2026)

### Public artifact verification

Built the optimized public-key APK from source at `be2d899` (app code as of `ac582dd`): version
1.4.0 (19), 73,071,787 bytes, SHA-256
`b19fca697ab1fe293b60064e4496c97ee129907dcd788e4a967ed5ffee9fae49`. The certificate matches the
existing public release certificate recorded below
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`). Release build and lint passed;
1,291 JVM tests ran with none failing (54 opt-in tests skipped); 78 script and 246 tool tests passed;
the website's 25 browser tests passed. The offline packaging audit (`verify_offline.sh`) passed, the
APK is 16 KB-aligned (`zipalign -c -P 16`), and all 23 native libraries pass
`check_native_alignment.py`. An instrumentation test on a Redmi 13C compiled every regular-expression
literal of the app with Android's engine. An earlier 1.4.0 public-key APK built on 7 October from
`a72b082` was never published and is superseded.

Collections are not attached to this release: the catalog downloads each one from Hugging Face at
a pinned revision, and each public copy was streamed and hashed in full before the catalog pointed
to it ([DATASETS.md](../../DATASETS.md#collections-the-app-offers)). The knowledge releases already on
GitHub stay for older app versions.

Phone checks used a locally signed build of the same app source on a Redmi 13C (Android 13),
installed over earlier 1.4.0 test builds with its data kept; the public-key APK was not installed on
a phone. Through setup, the phone downloaded and installed the model and six collections after each
checksum passed, then answered in airplane mode
([verification](../verification.md#v140-release-build-october-13)).

### Answer quality against the bounty bar

On 60 fresh questions written after the release build was frozen, graded blind twice against a
frontier model's web-researched answers, the default Qwen3.5 2B reaches 34% of the reference with
1.02 factual errors per answer, and the optional Qwen3.5 4B 35% on the 55 questions without a phone
position: the bounty's bar is not met. Two earlier fresh sets, on a candidate that withheld answers
(21%) and on the build before the last place fixes (34%), are reported as development data. The
measurement method, its limits (frontier references and graders of one family) and every graded
answer are published ([evaluation](../evaluation.md#140-release-build-on-fresh-questions-october-13),
[results](../fieldtest/results-1.4.0/)). The requirement ledger ([bounty-31.json](bounty-31.json))
records each requirement as pass, partial or fail with the evidence for it.

## v1.3.0 release handoff (5 October 2026)

### Public artifact verification

Built the optimized public-key APK from app source at `73297e6`: version 1.3.0 (17),
108,380,173 bytes, SHA-256
`28036d47f8a62e9e40b720b948d5206f4a53d58e4a62cbb4d0df05b3da42b267`.
The certificate matches the existing public release certificate recorded below
(`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`).
Release build and lint passed (0 errors); 574 JVM tests passed and 10 opt-in tests were skipped.
All 139 Python tests passed (57 scripts, 12 packtool, 6 benchmark, 64 builders).
Website checks: 25/25 passed.
APK Signature Scheme v2, offline packaging, `zipalign -c -P 16 4` and all 22 ARM64 ELF
alignment checks passed. No collection changed, so no knowledge release was published.
Phone checks used a locally signed build of the same source on a Redmi 13C (Android 13, airplane
mode, installed over the earlier build with data kept); the public-key APK was not installed on a
phone, and no new answer-quality score is claimed. The release notes disclose the remaining
limits, including thin named-city essentials lookups.

## v1.2.1 release handoff (3 October 2026)

### Public artifact verification

Built the optimized public-key APK from app source at `025c59a`: version 1.2.1 (16),
100,684,757 bytes, SHA-256
`6de600ef5a6c82500cefc76b61c22e360cf20292c94b7d34572cecfe31315e04`.
The certificate matches the existing public release certificate recorded below.
Release build and lint passed; 475 JVM tests passed and 10 opt-in tests were skipped.
All 112 Python tests passed (57 scripts, 12 packtool, 6 benchmark, 37 builders).
Website checks: 24/25 passed initially; the mobile-menu test timed out during scrolling
and passed on an isolated rerun. No website behavior was changed for this rerun.
Signature, offline packaging, ZIP alignment and all 22 ARM64 ELF alignment checks passed.
Essentials release files match their checksum manifest, and its pack size/hash match the catalog.
No public-key phone installation or new answer-quality evaluation was performed for publication.
Two citation-repair edge cases from review remain (a marker before a claim under a heading,
and a wrapped list item); the release notes disclose them. Passing build checks does not
establish that reasoning or citation accuracy is fixed.

### Earlier candidate checks

- GitHub channel: release `v1.2.1`, not a prerelease; app 1.2.1 (16). Notes:
  `docs/releases/current.md`. Knowledge release published alongside it:
  `knowledge-essentials-2026.10.02` (files staged locally, checksums in `SHA256SUMS`).
- Fixes: the file, photo, camera and pack pickers keep the foreground service running, after
  MIUI's memory service killed the app within about 20 s of opening the picker on a Redmi 13C
  (Android 13, 6 GB) on every attempt; attachment answers are checked against the files
  (citation repair, missing-item replies, time-pair correction, prose source IDs linked).
- Verified on 3 October: 485 JVM tests with zero failures (475 passed, 10 opt-in skipped);
  Python and website suites below. On the Redmi 13C (local-test key, airplane mode, six
  collections): the app survived 40 s in the file picker and the file attached; Berlin vegan
  lookup 8 s with six cited places; the Wi-Fi password question answered "doesn't mention" in
  0 s; the shuttle time converted correctly with one wrong aside; garden and Helios answers had
  the right conclusion and citations but a contradictory sentence. Rerun on the final 1.2.1 build:
  all four correct in one run each, with one wrong aside in the Helios answer. After the repeated-run
  changes (shorter answers, app-side 12-hour times, exception note), the garden answer was correct in 57 s
  with the note shown, and the shuttle answer read "21:30 (9:30 PM) [1]" in 44 s. Over five seeds on
  desktop the fixture questions scored 32/35, with the maintenance-hold exception right in three of five.
  Desktop before/after results
  are in [evaluation](../evaluation.md#attachment-reasoning-feedback-october-3).
- Not verified: the public-key APK on a phone, the in-place update from 1.2.0, a 12 GB
  GrapheneOS phone, and Essentials near-me lookups on a phone with a location fix.

## v1.2.0 release handoff (2 October 2026)

### Public artifact verification (3 October 2026)

Built the normal optimized release from app source at `f1dd1e8`, signed with the
existing public release certificate (`131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`).
APK size: 100,673,169 bytes; SHA-256:
`60253c8e0e8a3ebf28d7462cd313c7e59fef2d8a2059ec3c889d4e873c084e18`.
Release build and lint passed (zero errors, 38 warnings). Current JVM results:
463 passed, 10 opt-in tests skipped. Python checks: 57 script, 12 packtool,
6 benchmark and 36 builder tests passed. All 25 website browser tests passed.
APK signature, offline packaging, ZIP alignment and all 22 ARM64 ELF alignment
checks passed. All three staged new knowledge bundles match their checksum files,
and pack sizes and SHA-256 values match the app catalog. These are packaging and
regression checks, not a new answer-quality or bounty-acceptance score. A public-key
in-place update and a 12 GB GrapheneOS device remain untested in this handoff.

### Earlier handoff checks

- GitHub channel: release `v1.2.0`, not a prerelease; app 1.2.0 (15). Notes:
  `docs/releases/field-atlas-1.2.0.md`. Knowledge releases published alongside it:
  `knowledge-simplewiki-2025.12.29`, `knowledge-wikivoyage-guides-2025.12.29`,
  `knowledge-vegan-places-2026.10.02` (files staged locally, checksums in each `SHA256SUMS`).
- Verified on 3 October, including the search fixes in the next item: 473 JVM tests with
  zero failures (463 passed, 10 opt-in desktop tests skipped in the ordinary run; the ranking and
  routing ones were run against real packs on 2 October); Android instrumentation sources compiled, not run;
  111 Python tests (12 pack-tool, 57 script, 6 benchmark, 36 builder) and 25 website
  browser tests.
- Answer quality: the [24-question suite](../evaluation.md#v120-24-question-suite-october-2)
  run through the app pipeline on desktop gave 15 pass, 3 partial and 6 fail at first. Search
  fixes for the failures (instruction words in keyword search, honest replies for today's
  news, food stops beside museums, research-vocabulary false matches, "open now" wording),
  each with a regression test, brought it to 19 pass, 3 partial and 2 fail. Author review,
  fixed questions, no online baseline: not a bounty accuracy score.
- On the Infinix X6840 (Android 16, local-test key): Encyclopedia and Travel guides imported;
  place cards, source and place previews, location explanation, History passages and
  delete, Library collection menu and live dictation exercised by hand.
- Not verified at that handoff: the signed public-key APK (now checked above),
  public-key update over 1.2.0-rc.1, a 12 GB GrapheneOS phone, and answer quality beyond
  the questions above. Comparison answers can still come back without citations.

The sections below are the dated development log, kept as written at the time. Their test
counts, APK hashes, "current" and "not released" labels, and gate lists describe that day's
build; the handoff above is the current state.

## October 2 OpenStreetMap vegan places and UI refresh — released in v1.2.0

Vitalik's test question ("best vegan restaurants in [city I am currently in]") had little
offline coverage: Wikivoyage lists four vegan venues in Berlin and one in Tokyo. A new
keyword pack built from OpenStreetMap `diet:vegan` tags holds 52,064 places worldwide
(details and hashes in [DATASETS.md](../../DATASETS.md)). City questions list fully vegan
places first with addresses and check dates; "near me" questions use the phone's own
location through Android `LocationManager` and never send it anywhere. Neither path runs the
model.

| Question (Infinix X6840, offline) | Result | Total |
| --- | --- | ---: |
| Tell me the best vegan restaurants in Berlin | 6 cited fully vegan places | 16–17 s |
| Tell me the best vegan restaurants in Tokyo | 6 cited fully vegan places | 15 s |
| Best vegan restaurants near me | Location fix; no mapped place within 15 km | 6 s |

Retrieval with four enabled collections took about 16 s, against 7 s with three. Place
questions now search only place collections (identified from their first and last rows),
and collections are searched in parallel. On desktop, a cold Berlin lookup across the four
local packs fell from 1,491 ms to 290 ms; warm runs were about 230 ms either way. A desktop
SQLite test checks that the parallel search merges exactly like the sequential one. The phone
measurement is pending. The UI was refreshed on the existing palette: Material surface containers are now
defined (dialogs and switches had fallen back to lavender), research shows a three-step
progress tracker, structured source excerpts read as label/value rows, and buttons use
rounded rectangles. Verification: 437 JVM tests passed (4 skipped), Python builder tests
passed, release lint reported 0 errors, and each screen was checked on the phone after an
in-place install with data preserved.

## October 2 keyword search I/O fix — released in v1.2.0

The ~19 s LAN retrieval recorded below was disk I/O. The keyword query ranked every
match by `(bm25, chunk_id)` while selecting whole rows, so SQLite read the content row
(including passage text) of every matching chunk. "local", "area" and "network" each match
16k–24k chunks in the Biology and Travel packs. The query now ranks with index-only data
(rowid and bm25), takes the limit-th score as a cutoff, and reads content rows only at or
above it. Exact ties still break by `chunk_id`: row order differs from `chunk_id` order at
83 positions in the published Biology pack, so a rowid tie-break would not be equivalent.

- Page reads from a fresh SQLite connection (a proxy for cold phone I/O): Biology
  "local area network" 47,140 → 5,933; "aging rapamycin" 178,453 → 6,826; "cell"
  112,727 → 5,865; Travel "local area network" 32,530 → 3,239.
- Old and new SQL returned identical rows and order for 1,365 query/limit pairs (65
  queries, including 60 random ones from each pack's own vocabulary, × 7 limits) on the
  local Travel, Biology and Everyday reference databases. A new desktop SQLite test
  covers tie groups inserted in reverse `chunk_id` order; it fails when the tie-break is
  replaced with rowid order.
- The title-candidate query still reads 1.9k–5.1k pages for these terms; not changed.
- Verification: 411 JVM tests passed, three skipped (the two existing opt-in tests and
  the new desktop SQLite test, which passed separately with desktop SQLite enabled), zero
  failures/errors. Signed with the matching local-test key and installed in place
  (`adb install -r`, data preserved); APK SHA-256
  `e2e2f9602e0deb60eac0fc471334206930e736fbf1985910a914a8911b075357`. Offline packaging
  audit and all 22 ARM64 ELF alignment checks passed.

| Question / run | Retrieval before → after | Lead shown before → after | First word before → after |
| --- | ---: | ---: | ---: |
| Tell me about local area network / process-cold | 18.53 → 7.66 s | 23.0 → 12.2 s | 67.32 → 55.38 s |
| Tell me about local area network / warm | 19.61 → 7.00 s | 23.6 → 8.6 s | 67.93 → 50.83 s |
| What is buoyancy? / process-cold | 1.99 → 2.27 s | 6.7 → 8.6 s | 67.31 → 73.79 s |
| What is buoyancy? / warm | 1.56 → 1.52 s | 3.6 → 3.4 s | 66.92 → 66.33 s |

The same overview source and verbatim lead were selected in every run. Android reported
no active default network. Single runs on one phone; buoyancy differences are within
run-to-run variation and are not claimed as a change. Raw results: ignored
`build/phone-release-check/search-io-device-matrix.json`.

## October 2 source-first overview answers — released in v1.2.0

The October 1 boat runs showed the model distorting a correctly retrieved passage.
For "what is X" / "tell me about X" / "explain X" questions, the first sentences of the
matching reference overview are now shown verbatim, with their citation, as soon as
retrieval finishes and before model generation starts. The labelled, unverified model
explanation then streams below them. If generation fails after the lead is shown, the
cited lead is kept and the failure is stated; without a lead, failures behave as before.

- Selection is deliberately narrow: only the first chunk of an overview section named by
  the question, only sources actually packed into the prompt (so the citation number
  matches), whole sentences only, and the opening sentence must name every subject term
  and pass the existing definition check. Comparisons, source-only and venue questions
  are unchanged.
- Run against all 63 first overview chunks of the local Everyday reference 0.3.0 pack
  (with "What is <title>?"): 53 produced a lead, and each was manually confirmed to be
  a definition of the requested subject. The 10 without a lead included non-definitional
  openings (e.g. "Most photosynthetic organisms…") and long appositives; those fall back
  to the existing answer path. This checks selection precision, not answer correctness
  or recall on unseen packs.
- This doesn't change the model's accuracy. Model text below the lead keeps its
  unverified label and can still be wrong; the lead only ensures the first thing shown
  is the saved source's own wording.
- Overview subjects now drop a leading "a"/"an" as well as "the", so "What is a boat?"
  matches "Boat — Overview". This also applies to the existing overview relevance gate.
- Verification: 410 JVM tests passed, two opt-in tests skipped, zero failures/errors
  (ten new tests cover verbatim selection, citation numbering, later-chunk/incidental
  rejection, leading articles, abbreviations, and generation failure with and without a
  lead). Release Kotlin compilation and release lint passed with zero errors.

### Phone check (Infinix X6840)

Signed with the local-test key after confirming the installed certificate matched
(`ca2642c7…`), then installed with `adb install -r`; app data was preserved. Final
installed APK SHA-256:
`8e8e33aec3b0922badd2056aa859a138eb4ef356e86e906b0d2de8b954cef946`. Offline packaging
audit and all 22 ARM64 ELF alignment checks passed on that artifact. The four
buoyancy/LAN runs used the preceding build (`6b307364…`), which differs only by the
article fix. Android reported no active default network in every run; this is not a
traffic audit.

| Question / run | Lead shown | Retrieval | Model first word | Total |
| --- | ---: | ---: | ---: | ---: |
| What is buoyancy? / process-cold | 6.7 s | 1.99 s | 67.31 s | 116.82 s |
| What is buoyancy? / warm | 3.6 s | 1.56 s | 66.92 s | 127.84 s |
| Tell me about local area network / process-cold | 23.0 s | 18.53 s | 67.32 s | 106.81 s |
| Tell me about local area network / warm | 23.6 s | 19.61 s | 67.93 s | 113.65 s |
| What is a boat? / process-cold (final build) | 5.6 s | 4.06 s | 73.35 s | 112.12 s |

- "Lead shown" is wall time from tapping Start research until uiautomator saw the
  heading, polled at roughly 1–2 s resolution; the other columns are the app's metrics.
- Every lead was the correct verbatim opening of the matching Wikipedia overview, and
  the source list showed that overview as the cited source. Citation tapping was not
  exercised in these runs. Model text below still contained errors: one buoyancy run said
  buoyancy requires "a non-inertial reference frame (like gravity)", and a LAN run
  described Wi-Fi as a wired LAN technology. Both stayed under the unverified label.
- LAN retrieval took about 19 s against 2–4 s for buoyancy/boat, and the lead waits for
  retrieval. The cause has not been investigated. The model sometimes repeats the lead
  as a quotation in its own section; this is a cosmetic duplicate.
- Raw results: ignored `build/phone-release-check/source-lead-device-matrix.json` and
  `source-lead-article-device-matrix.json`. Single runs, not a latency distribution or
  an answer-quality pass. No public release, commit or push was made.

## October 1 readiness follow-up — not released

### Answer diagnosis and retrieval correction

Found and fixed two code defects: prompt excerpt selection used exact words while
retrieval accepted word variants, and a later explanation filter overrode strong
semantic matches. The existing 0.78 semantic threshold is retained; travel exclusions
and explicit overview/comparison rules remain. Small vector indexes (at most 10,000
entries) no longer require a keyword in their discovery summary before being searched.
Regression tests cover word variants, adjacent qualifications, weak/invalid scores,
travel exclusions and the small-index routing boundary.

Built a local Everyday reference 0.3.0 semantic preview from unchanged 0.2.0 passages.
The archive is 42,108,940 bytes, SHA-256
`c0142831da0017d6755b6f52c1648212c3c66b2925150abc1204e53d4a598a4a`.
Imported through Library; 0.2.0 is retained but disabled to avoid duplicate results.
Travel and Biology remain enabled. No model was replaced or downloaded on the phone.

The actual Kotlin pipeline now selects “Boat — Buoyancy”, but the generated desktop
answer still reverses a separate boat/raft distinction. Shorter instructions,
unbounded/bounded thinking and an alternate model did not establish full correctness.
See [evaluation](../evaluation.md#answer-root-cause-checks-october-1-local-development)
for recorded controls and rejection reasons. None of those inference settings or
model candidates was promoted. This is not a model-accuracy or stable-release pass.

394 regular JVM tests passed (two opt-in tests skipped), as did 57 script tests,
release build/lint and instrumentation compilation. Lint: zero errors, 41 warnings.
All 22 ARM64 ELF alignment checks, ZIP alignment and the offline packaging check passed.
The normal release was signed with the freshly verified installed certificate and
installed with `adb install -r`, preserving app data. Direct installed APK SHA-256:
`c47169ed5752b35994fab1b0feaa7659db70ac84a3f96642327e9c8c7d9e662b`.
Private artifact: `build/reasoning-diagnosis/semantic-release-signed.apk`.
Phone answer repetitions are recorded separately in
`build/reasoning-diagnosis/semantic-device-matrix.json`.
No public catalog update, release, commit or push was performed.

Completed all four installed-build phone repetitions with no active default network
reported (not a traffic audit):

| Question / run | Retrieval | First word | Total | Observed answer quality |
| --- | ---: | ---: | ---: | --- |
| LAN sharing / process-cold | 19.94 s | 73.50 s | 134.27 s | Correct “yes” core claim; unnecessary piracy/background material. |
| LAN sharing / warm | 23.38 s | 78.09 s | 117.44 s | Correct “yes” core claim; overgeneralizes internet sharing as WWW-linked. |
| Boats / process-cold | 4.92 s | 60.51 s | 94.47 s | Correct buoyancy passage retrieved, but generated text reverses the boat/raft distinction and falsely says all fully submerged objects float. |
| Boats / warm | 5.76 s | 61.66 s | 101.51 s | Same correct passage; generated text falsely says boats remain afloat even when overloaded. |

The earlier LAN No/Yes contradiction did not recur in these two runs; this is not
a general correctness or speed pass. None produced an accepted source quotation.
Mixed-answer attribution deliberately strips unverified model citation markers;
zero accepted citations must not be treated as proof that retrieval failed.
Opened “Boat — Buoyancy” in the phone source viewer and confirmed the local text,
including the overload/sinking qualification, and pinned Wikipedia revision URL.
Thus the remaining observed boat errors occur after adequate evidence reaches the
model. The model is unchanged; alternate inference settings/model experiments
remain rejected private diagnostics. Test processes finished, with app data intact.

### Everyday reference phone installation and tests

After the phone reconnected, verified its installed certificate matched the
prepared normal-release update and installed with `adb install -r`. Direct device
APK SHA-256 matches `35dbf24d1d45dfa78844b4be0584e7eaef57ccc5b002bfca67ac39f2dec1fbb3`.
Imported Everyday reference 0.2.0 through Library's normal file picker. The
transferred pack hash matches `1a874462b97877909d1ddca21ce59481cdd4b786f5a4f213fe10a02b67f0bbc9`.
Preview, Travel and Biology are enabled; the existing model remains installed.
No app data clearing, uninstall, radio changes or public publication occurred.

Two process-cold queries completed with no active default network reported:

| Query | Retrieval | First word | Total | Observation |
| --- | ---: | ---: | ---: | --- |
| Sampling bias / large survey | 21.76 s | 59.89 s | 89.72 s | Correct topic definition retained; explanation follows the selected passage, but no accepted citation and completeness is not certified. |
| LAN sharing without internet | 18.36 s | 71.87 s | 105.16 s | Three reference passages retained; **answer fails**: opens with incorrect “No” and ends by correctly saying LAN sharing works without internet. |

Opened the Internet passage in the source viewer and confirmed local text and
pinned revision URL were present. Raw UI evidence/timings are in
`build/phone-release-check/everyday-reference-device-matrix.json`. Pipeline times
exclude model preparation and UI input. These are single runs, not a latency
distribution, traffic audit or answer-quality pass. Phone left on the completed
result. Installation and retrieval work; inconsistent model generation remains
demonstrated on-device, not only on desktop.

### Everyday reference initial desktop candidate — before phone installation

Built a separate 60-article reference preview directly from pinned Wikimedia sources,
preserving paragraph context and attribution. The 4,337,718-byte 0.2.0 pack rebuilt
byte-identically.
This is optional development material, not a catalog publication or accuracy pass.

Implemented a tested recall fix for explicitly named multiword reference
definitions (e.g. sampling bias), requiring the definition and topic terms in
the body rather than trusting a title alone. Final paired desktop runs used the
same app/model/tool identities; sources are now available for seven non-live
questions, but generated answers retain factual errors. No winner/readiness
claim follows. Phone disconnected during this work: the previously installed
signed release and its collections remain unchanged.

Verification: 390 regular JVM tests passed (two opt-in tests skipped), 86 Python
tests passed, release build/lint and instrumentation compilation passed. Lint
reported zero errors and 41 warnings. Offline packaging, ZIP alignment and all
22 ARM64 ELF checks passed. Prepared, **not installed**, normal release signed
with the existing local-device key:
`build/phone-release-check/everyday-reference-signed.apk`, SHA-256
`35dbf24d1d45dfa78844b4be0584e7eaef57ccc5b002bfca67ac39f2dec1fbb3`.
Reverify the phone's installed certificate when reconnecting before installation;
no device-certificate check was possible this turn. Public catalog unchanged.

### Implemented routing and explanation-relevance fixes

- Missing attached-file requests now ask for the file before retrieval or model
  generation. Explicit live local-status requests explain the offline limitation
  without searching unrelated papers. These responses can be submitted without
  waiting for the model to load. Supplied attachments retain their reading path;
  quoted examples and ordinary saved-source questions are not treated as missing files.
- General explanations reject structured travel listings and require stronger
  topic coverage in a title or an explanatory passage. Two incidental title words
  no longer satisfy a longer question. Positive regressions preserve genuine
  explanatory passages, reference comparisons and cross-article coverage.
- Initial 16-case rerun rejected the aging/boats metaphor and plant-query noise,
  but exposed another weak title match. After tightening that rule, the exact
  shipping-code check (`build/routing-fix-shipping/report.json`) retained zero
  unrelated sources for metal/wood and LAN questions. LAN recovered the correct
  no-internet core answer; Berlin retained four saved listings. Missing report
  and live road closures used zero sources and zero model calls.
- A shorter model-only prompt was tested and rejected: concision improved but a
  seasons answer introduced an incorrect hemisphere/month statement. That prompt
  change is **not included**. Experimental reports are retained separately under
  ignored `build/routing-fix-final-matrix/` and must not be presented as shipping
  behavior. The earlier matrix is in `build/routing-fix-matrix/`.
- These fixes remove demonstrated routing/relevance failures, not every model
  error. The shipping LAN answer still invents a software-license requirement;
  general model answers remain explicitly unverified. The lexical gate is not
  semantic validation, and foundational reference coverage is unchanged.
- Signed normal-app device tests confirmed missing-file responses in 7/0 ms
  (process-cold/warm) and live local-status responses in 109/1 ms, with zero
  retrieval and generation. These are pipeline timings, not launch-to-answer
  measurements. The test exposed a misleading generic “Model-generated” label
  and library-download suggestion; input notices now omit that suggestion and
  identify themselves as notices with no model generation.
- On the same pre-UI-correction build, the LAN core answer was yes in both phone
  runs, with zero supporting sources, but generated details still failed review
  (e.g. requiring identical operating systems in the cold run). Retrieval/planning
  took 64.94/63.62 s; first word 79.76/78.61 s; total 130.72/125.03 s. No general
  latency improvement is claimed. Raw device evidence is retained in
  `build/phone-release-check/routing-fix-device-matrix.json`.
- Verification after the UI correction: 389 JVM tests passed, two opt-in tests
  skipped, no failures/errors; release build, lint and instrumentation compilation
  passed. Lint: zero errors, 41 warnings. Offline packaging, ZIP alignment and all
  22 ARM64 ELF alignment checks passed. Signed normal release installed with
  `adb install -r`, preserving data and matching the existing device certificate.
  Installed APK SHA-256:
  `86495c9f68cfbfc1e33e2742a897ce2e8ed032d7f6624ca558c1ca3ee758d474`.
  No public release, commit, or push was performed.
- Final installed-build cold/warm retest passed all four notice checks: correct
  “Research notice · no model generation” label, no irrelevant library suggestion,
  zero retrieval/generation. Missing-file totals: 4/0 ms; live-location totals:
  11/1 ms. Evidence: `build/phone-release-check/routing-fix-notice-device-matrix.json`.
  No active default network was reported; radio settings were not changed. This
  is not a traffic audit. Test processes finished and the phone remains on the
  completed result.

### Fixed matrix and repeated phone evaluation

Completed a frozen 16-question development matrix, three model-only controls and
four intended phone query runs. No app changes or new
installation in this evaluation; existing signed candidate remained installed.

- Current selection still admits metaphors, narrow studies and incidental overlap.
  The boats query matched an aging-advocacy idiom; LAN sharing was incorrectly
  declared internet-dependent. Model-only corrected the LAN core claim but retained
  other errors; boats and height controls also failed correctness review.
- Phone ice first word: 32.06/31.96 s; total 82.10/67.07 s with differing output
  lengths. Berlin: 11.08/11.05 s, four sources, no model generation. These exclude
  startup/preparation and are not a representative latency distribution.
- Missing-report/live-fact requests did not fabricate the requested personal/live
  information, but some still retrieved and cited irrelevant clinical material.
- Next implementation priorities: explicit missing-input/live-fact routing,
  intent-aware evidence selection with positive recall checks, and foundational
  reference coverage. Neither keyword matching nor a model-only fallback is a
  complete quality solution. Release gate remains open.

### Causal-query fix and phone retest

Following the smoke-test failure below, short causal explanations now require all
original content terms in the passage body and exclude structured place listings.
Explicit comparisons retain their separate-subject behavior. When a short causal
query has no accepted evidence, it skips generative keyword planning and gives a
labelled model-only answer. This conservative lexical rule can miss useful synonym
passages; it is not a semantic verifier or new source coverage.

- 384 JVM tests: zero failures/errors, two skipped. 57 script tests passed.
  Release build/lint and native ELF/ZIP/static packaging checks passed.
- Desktop replay rejected irrelevant ice-question sources; existing Berlin and
  mitosis/meiosis answers remained byte-identical. No independent quality claim.
- Installed signed optimized release in place on Infinix using the matching
  local-test key; SHA-256
  `620224c51c6c59d5ec79680a2ddbd4e2a5c2d2d50bbd7c62c4b616984f0ea104`.
- Exact question `Explain why ice floats on water.`: retrieval 13.16 s, first word
  29.41 s, total 67.55 s, 147 generated tokens. No unrelated saved passages or shop
  quotation; no invalid citation warning. Earlier baseline: 92.77 s first word,
  119.87 s total, 102 tokens. These are **single observations with different output
  lengths and a warm final model**, not a controlled speed benchmark.
- An intermediate filtering-only build still took 118.45 s: planning inflated
  retrieval to 59.26 s. The final route removes that extra model turn. An automated
  input attempt missing its first character was stopped and excluded before the
  exact-question retest. Cancellation allowed a subsequent query.
- Network remained inactive; no ANR since boot or app crash found in the inspected
  crash buffer. Evidence/screenshots remain under ignored `build/phone-release-check/`.
  Broader retrieval quality, synonym recall, cold/warm latency distribution and
  remaining release gates are still open. No public release was published.

### Phone smoke test — owner resumed device testing

The owner subsequently authorized phone testing. Installed the optimized normal
`xyz.fieldatlas` release in place on Infinix X6840 using its verified existing
local-test certificate, without uninstalling or clearing data. Signed APK SHA-256:
`758450133641ea55e7e3a17c67fa4c05219ac2da10d686e21e2f8cc5d7481c03`.
This is not public-key upgrade validation or publication.

- Cold activity launches: 1,013 and 1,335 ms, not model-ready measurements.
- Model, both collections and prior history remained available. Berlin lookup
  completed with four dated/unranked sources; citation 1 opened its matching saved
  passage. The new answer survived force-stop/relaunch.
- `Explain why ice floats on water.` completed after a brief home/return transition,
  but **failed relevance and answer quality**: retrieved an ice-cream shop and a
  drug-delivery study, then repeated irrelevant shop text in the explanation.
  App metrics: retrieval 13.88 s, first word 92.77 s, total 119.87 s,
  102 generated tokens, 0.9 tok/s. Zero of four sources cited; unmatched citation
  warning shown. Evidence filtering and generation latency remain release blockers.
- Android reported no active default network. Airplane setting was on and Wi-Fi
  off; mobile-data setting remained on. No radio settings were changed. This is
  not an all-radios-disabled acceptance run or network-enabled traffic capture.
- No ANR since boot and no Field Atlas crash in the inspected crash buffer.
  Phone uses 4-KB memory pages; it does not validate 16-KB runtime behavior.
- Local record/screenshots: ignored `build/phone-release-check/`. Download recovery,
  voice recognition, full attachment/UI matrix, peak resources, GrapheneOS and
  independent answer-quality evaluation remain unverified on this APK.

### Subsequent context and native-compatibility pass

- Reference overview selection now retains an immediately adjacent retrieved chunk
  from the same document, title and source when an explanatory anchor is present.
  It does not fetch arbitrary neighbors or recursively extend the window. Bounded
  requested overview passages (at most 2,400 characters) remain whole in the prompt;
  the existing total evidence budget still applies. Three new JVM tests cover
  provenance, adjacency and retaining complete paragraphs within the budget.
- Model installation rechecks the current app footprint and free-space reserve
  after downloading, before committing the model. Rejection leaves the verified
  staging file available for retry. This is still not an atomic OS quota.
- Direct ELF inspection found the previously packaged `libvosk.so` had 4-KB LOAD
  alignment despite the APK passing ZIP alignment. Updated Vosk 0.3.47 to 0.3.75
  (transitive JNA 5.18.1). All 22 arm64 libraries in the new APK pass the new
  `scripts/check_native_alignment.py` check, now wired into CI with four unit tests.
  This checks ELF segment alignment, not speech accuracy or runtime compatibility.
  See [Android's separate ELF and ZIP checks](https://developer.android.com/guide/practices/page-sizes)
  and the [published Vosk artifact](https://repo.maven.apache.org/maven2/com/alphacephei/vosk-android/0.3.75/).
- Local verification: 382 JVM tests, zero failures/errors, two opt-in tests skipped;
  91 Python tests passed (57 scripts, 16 builders, 12 pack tooling, six benchmarks).
  Release build and instrumentation compilation passed. Lint: zero errors, 43
  warnings; native alignment warnings are gone, dependency-version notices changed
  after online resolution. No wholesale dependency upgrades were performed.
- Final unsigned APK: 100,473,525 bytes; SHA-256
  `6149e6cb6606e0241b18152bd2b78f6256a1e746648a0b79058f7a55ea7f8991`.
  Offline packaging, ELF alignment and `zipalign -c -P 16 4` passed. No phone
  installation, speech runtime test, signing, push or publication was performed.
  Device work remains deferred by the owner. Remote CI has not run these changes.
- The 11 known automatic questions were replayed with the same model, sampler and
  expanded pilot database in `build/release-context/automatic/report.json`. Ten
  visible answers are byte-identical to the preceding run. Database/spreadsheet
  receives four instead of three sources, but still wrongly generalizes databases
  as interconnected tables; this is not a quality pass. A separate two-question
  manual-selection replay in `build/release-context/manual/report.json` now sends
  all four selected database/spreadsheet passages unchanged (previously two were
  dropped). Its answer avoids that blanket claim but remains overly broad about
  enterprise scale. The algorithm answer still reverses the termination distinction
  despite both selected passages. All 13 generations completed; none constitute
  independent holdout validation or proof of correctness.
- The three existing Biology/Travel/source-only regression questions were replayed
  in `build/release-context/regression/report.json`; all three visible answers
  remain byte-identical. Existing answer defects remain, not newly scored passes.
  All three owned evaluation servers were stopped after completion.

### Earlier October 1 measurements

The entries below are newer than the historical measurements later in this file.
No APK was installed, signed for publication, committed, pushed, or published in this follow-up.

- Provisioning now measures logical bytes across APK/split APKs, native libraries,
  app data and cache, device-protected data, app-specific external files/cache,
  unregistered partial downloads and extraction staging. Overlapping roots are counted
  once, symlinks are not traversed, and scan errors fail closed. Imports check staged
  archive plus extraction growth; resumed model downloads reserve only remaining bytes.
  AppContainer serializes all model downloads, collection downloads and imports.
- This improves admission checks; it is **not an OS-enforced total-storage guarantee**.
  Concurrent history/cache growth and OS-managed storage still require device measurement.
  Metadata reserve is conservative headroom, not a measurement of every future allocation.
  No user files are deleted to make room. The global storage release gate remains open.
- CI now runs the 16 builder tests, including offline reproducibility fixtures, using
  an isolated environment with the existing pinned reference-builder requirements.
  Installation instructions identify the published 1.2.0-rc.1 versus legacy 1.1.10
  and unpublished development changes. The release asset listing was checked read-only.
- The APK audit originally failed on ACCESS_NETWORK_STATE introduced by setup's
  connectivity observer. The observer was inspected; it does not initiate requests.
  The audit now permits this read-only permission and rejects CHANGE_NETWORK_STATE,
  CHANGE_WIFI_STATE and WRITE_SETTINGS. Two regression tests cover this boundary.
  Runtime traffic remains unverified. See Android's
  [permission documentation](https://developer.android.com/reference/android/Manifest.permission#ACCESS_NETWORK_STATE).
- Verification: 379 JVM tests, zero failures/errors, two opt-in desktop tests skipped;
  release assembly and full release lint succeeded (zero errors, 41 warnings).
  Android instrumentation sources compiled, not executed. Python suites: 53 scripts,
  16 builders, 12 pack tooling, six benchmark tests. Remote Actions were not triggered.
- Unsigned APK packaging audit passed: 100,072,753 bytes, SHA-256
  `75f5ef8e873e2770e6b74bfdb8421d0afb38676de4473da4fb6a71d673acc849`.
  This is not an installable signed release or evidence of public-key upgrade compatibility.
- The frozen inference controls described in `docs/evaluation.md` recorded 48 generations
  on two known failed questions. Neither sampler establishes release quality. The app's
  inference settings and model remain unchanged; automatic verification stays disabled.

Next gates: correct full-answer failures on fixed tests and an independent holdout;
validate actual provisioning/recovery and total footprint; run optimized on-device
offline, network-enabled traffic, startup, resource and UI checks; then freeze, sign,
test public-key upgrade compatibility and publish the exact reviewed artifact.

## v1.2.0-rc.1 prerelease handoff (historical)

- GitHub channel: `v1.2.0-rc.1`; app 1.2.0 (14). See `docs/releases/field-atlas-1.2.0-rc.1.md`.
- Public-key APK SHA-256: `6d688a3632aa77650996aec3ae7ff4e887b7d772d9f2995ea0d8e67b71837b7f`.
- Infinix update installed in place with the existing local-test key; APK SHA-256
  `d52c63d24ebcf87fbf394da552b54738408f44b713eb9becb87885ed97b347c6`.
- Public signing certificate matches the historical release certificate. Public-key
  update compatibility has not been exercised on the local-test-key phone.
- Current fixes include parenthesized/grouped citation normalization, compact answer
  headings, source badges, possessive overview relevance, bibliographic-header filtering,
  and deterministic evidence-gap responses for unsupported source-only requests.
- Fresh four-question desktop run: Berlin produced four cited listings; unsupported
  source-only request returned an evidence gap; history and biology used model-only
  responses. History still failed quality review. This is not an accuracy pass.
- The following sections retain earlier measurements with their original limits;
  their APK hashes and counts do not identify this latest artifact.

## Earlier local candidate, versionCode 14 (historical)

- Version 1.2.0, versionCode 14; source contains uncommitted changes.
- Installed APK SHA-256: `8cfadcd86f603a9d0bbeba9f900fab8f2dcf612394bd53c86307d46392fe0446`.
- Signing certificate: Local Test Build, SHA-256 `ca2642c756215990c115687d41cb495621a02eeeb83f8e4d2cf6bcf9c9bb8989`.
- Historical public-release certificate: `131127512c99a625acd0dd4baf20e1c7cd240b0fd573449197070000e3d6b666`. The original owner keystore was located outside the repository and its certificate matches. No key rotation is needed. Public-signed build/update verification is still required; the phone currently uses the incompatible local-test certificate.
- This APK includes the canonical benchmark filename cleanup, native GC-safety fix, passage-based scholarly ranking changes, and mixed-answer attribution guard. Installed over the existing app without clearing saved data.

## Verified observations

| Check | Evidence and limits |
| --- | --- |
| JVM tests | 293 passed after mixed-answer changes, with zero failures, errors, or skips |
| Python tests | 44 passed: 26 script, 12 pack-tool, and 6 benchmark tests |
| Canonical benchmark | Debug-generated and merged asset matches `benchmarks/questions.json`; only this benchmark file is maintained |
| Android UI tests | Compiled; not executed in this audit |
| Release build and lint | Passed on current candidate; lint had 0 errors, 37 warnings |
| APK packaging | Offline-core packaging audit passed on the installed APK; reflection/alignment checks were on an earlier artifact and remain to be repeated |
| Saved Travel pack | Imported successfully on Infinix X6840 without a download |
| Travel download | User reports successful earlier in-app download; not independently replayed |
| Model/Biology downloads | Unverified; user requested saved packs only |
| Offline operation | Android reported no active default network during query checks; no network-enabled traffic capture performed |
| History/source/reopen | Three answers retained across restart; Berlin citation opened its matching saved passage |
| Resources | Sampled PSS 1,592,148 KiB during an earlier biology run; not peak RAM. Total installed usage not measured |
| Cold activity launch | Earlier run reported 1,165 ms; not model-ready time |

The phone already contained Qwen3.5 2B and Biology & longevity. Travel places was imported from a saved archive. These are not clean-install observations.

## Answer quality and performance

- Berlin vegan lookup returned four cited listings in 5 seconds before the routing change, and 8 seconds afterward. The answer correctly disclosed unranked/stale listings; some checks date to 2018–2020.
- Tokyo vegan lookup returned one cited bakery. This is limited coverage, not a satisfactory comprehensive recommendation.
- The original mitosis/meiosis comparison completed in 50 seconds without sources because the old discovery-summary gate skipped Biology.
- The saved Biology database contains 727 passages matching mitosis, 298 matching meiosis, and 32 matching both. Counts establish searchable material, not that all passages answer the question.
- Keyword retrieval now considers enabled packs regardless of summary wording. Expensive vector scans remain selectively gated; relevance filtering remains active.
- Native logs then measured about 110 seconds processing the evidence prompt before generation. The run was stopped; a complete grounded answer was not scored.
- Prompt packing now selects relevant sentences with adjacent context, keeps wrapped sentences intact, shortens metadata, and retains full-source citation mappings. Oversized units are omitted with an incomplete-evidence warning rather than clipped mid-claim. Distant qualifications may still be outside an excerpt; this is not a complete-document synthesis guarantee.
- The GC-safe candidate completed the exact mitosis/meiosis comparison offline: start 06:48:46, native prompt processing 06:49:06.442–06:50:53.965 (107.5 seconds), completion 06:52:22.695 (about 216 seconds total). The answer displayed five cited local sources. This single run does not demonstrate a meaningful improvement over the earlier 110-second prompt processing measurement.
- **Citation quality failed a spot check:** citation 5 for the claim about genetically identical mitotic daughter cells supporting growth/repair opened a passage from “Human female meiosis revised…” about chromosome segregation errors, not support for that claim. The answer also digressed into fertility/IVF and omitted a clear two-versus-four daughter-cell comparison. Finding sources is not sufficient evidence of answer quality.

## Remaining release gates

1. Expand startup regression coverage; two cold starts passed locally, not a guarantee against all ANRs. Improve Biology ranking/citation support and latency, then repeat quality checks.
2. Build with the recovered, certificate-matched public-release key and verify public-app update compatibility without erasing user data. Do not replace the phone's test-key installation by uninstalling it.
3. Run model/Biology download, cancel/retry, and integrity recovery tests when authorized. Travel download is user-verified, not independently recorded.
4. Run a frozen question set against a named comparable baseline. Historical free-router scores do not measure this candidate; no greater-than-50-percent quality claim is established.
5. Complete connected UI, attachment/OCR, voice, background/cancellation, and persistence regressions.
6. Measure first-token latency, peak RAM, thermal behavior, total storage, and cold model readiness. Verify no research traffic with networking available.
7. Verify supported GrapheneOS compatibility or disclose it as untested.
8. Refresh installation/release notes, freeze the tested commit/version, re-run artifact checks, sign correctly, and record the exact build's public demo.

Private screenshots, UI dumps, memory samples, and bug reports stay under ignored `build/`. No new public release, tag, post, or claim has been made. See [evaluation](../evaluation.md) for the benchmark explanation and the 24-question suite.

## Startup freeze investigation

The 06:30 ANR trace shows the main thread waiting for garbage collection during text layout, the GC daemon waiting for thread checkpoints, and a dispatcher worker holding ART's shared mutator lock in native `InferenceEngineImpl.load` (checkpoint dump latency 6,011 ms). Model loading already runs off the UI thread.

The JNI wrapper used `FastNative` on model loading and decoding. [Android's API guidance](https://developer.android.com/reference/dalvik/annotation/optimization/FastNative) prohibits this optimization for long-running or I/O-bound native calls because it can block garbage collection. The wrapper now uses ordinary JNI transitions; signatures and persisted data are unchanged. The reproducible native patch was updated and reverse-application checked. A focused code review found no blocker.

Two cold activity starts passed on the Infinix (1,390 ms and 1,053 ms; not model-ready timings). Native model loading took about 21 and 18 seconds respectively. The second run accepted the full comparison question while preparing the model. GC completed during preparation and generation; no new ANR appeared in the sampled logs/exit history. The completed answer persisted across restart. These are manual regression observations, not an automated stress test or a release sign-off. Private captures remain in `build/biology-retrieval-audit/`.

## Passage ranking follow-up

- MeSH indexing lines no longer count as passage evidence or enter the generated prompt; original source text is retained in the viewer. Body coverage ranks scholarly candidates before FTS truncation and final selection.
- Unambiguous single-word comparisons such as “Compare mitosis and meiosis.” prioritize those subjects over trailing instructions. Multiword or ambiguous comparisons retain the previous relevance checks. Regression tests cover ambiguous trailing clauses and generic-word matches.
- A candidate set containing MeSH-tagged scholarly material receives at most four sources and 3,000 evidence characters, preserving whole excerpt units and an incomplete-synthesis warning. This also covers untagged chunks mixed with tagged chunks. These limits are a latency tradeoff, not proof that all relevant evidence was retained.
- An intermediate candidate completed in about 160 seconds but still used eight sources because the original limit incorrectly required every chunk to contain a tag. That mixed-chunk bug was reproduced and fixed with a regression test.
- Current candidate, exact comparison: start 07:19:29; native prompt processing 07:19:49.821–07:20:50.285 (60.5 seconds); completion 07:21:32.276 (about 123 seconds total). Four sources were packed, three cited. Compared with the earlier 216-second run / 107.5-second prompt processing, this is a promising single-run improvement, not a controlled benchmark score.
- **Citation acceptance still fails:** citation 4 for two genetically identical mitotic daughter cells and tissue repair opened “CHK1 controls zygote pronuclear envelope breakdown…” whose passage does not establish that claim. The answer gives a basic comparison, then inconsistently says the excerpts cannot answer it. Prompt instructions and lexical overlap do not guarantee entailment; do not claim citation reliability fixed.
- Berlin travel lookup on both the intermediate and current candidates retained the same four cited listings and stale/unranked disclosure. No downloads or pack modifications were used for these checks; Android reported no active default network.

The following mixed-answer change addresses false attribution, not general claim correctness. Repeated prompt-only changes are not an adequate release gate for this model's unsupported citations.

## Mixed-answer follow-up

- General explanatory questions now permit model knowledge alongside retrieved passages, with an explicit “Model explanation—not verified against saved sources” label. Travel venue lookups and source-only/attachment paths retain their separate evidence policies.
- In mixed answers, only a verbatim quotation found in the corresponding saved passage retains a clickable source marker. Unmatched claims become unverified model text without source links. This establishes quotation attribution, not truth, relevance, or completeness; qualifiers elsewhere in a source may still matter.
- Streaming, history, answer previews, and benchmark exports use the same attributed answer. Discarded model citation markers remain visible as a diagnostic flag, including when another valid quote uses the same source number.
- 293 JVM tests passed with zero failures/errors/skips, Android instrumentation tests compiled, and 44 Python tests passed. Focused review found no remaining blocker in this delta. Release build/lint passed (0 errors, 37 warnings), offline-core packaging audit passed, and the candidate was installed over the existing app.
- Exact biology comparison ran offline at 07:46:37–07:48:42 (about 125 seconds wall clock; native evidence prefill 07:46:59.852–07:48:02.614, 62.8 seconds). The unverified explanation had no clickable citations. One retained quote, beginning “Advances in genomic and imaging technologies…”, opened the corresponding passage and matched it. A non-verbatim aneuploidy quote lost its citation and remained labelled unverified.
- **Quality still does not pass:** the response overgeneralizes gamete outcomes as four sperm or eggs, and includes tangential aneuploidy material. The linked quotation is genuinely from the saved passage but is not useful support for the main comparison. Attribution enforcement is not an accuracy or usefulness guarantee, and this timing is not an improvement over the previous candidate. Ready-card preview retained the unverified label.
- Berlin regression retained four cited listings (Vedis, Kopps, Chay Viet, St. Bess), explicitly unranked and potentially stale. After force-stop/relaunch, both new answers remained in History, including the biology attribution warning. Activity cold launch reported 1,202 ms (not model-ready time). No new ANR was recorded in the sampled exit history. These are manual observations, not full regression coverage.
- The original release signing keystore was recovered outside Git, and its certificate matches the historical public release. No secrets were printed and no new key was generated. The phone's local-test installation is preserved.

## Desktop evaluation path

- Added an opt-in JVM runner using the app's current Kotlin research orchestrator, keyword retrieval, prompt packing, venue routing, and answer attribution. It uses a locally built pinned llama-server with the saved Qwen GGUF and extracted Biology/Travel SQLite databases. No Android installation or model download was needed.
- The first run generated answers but failed on Gradle configuration-cache serialization. The launcher now disables that cache for this opt-in task; subsequent combined-pack and model-only commands exited successfully. Server processes were stopped after each run.
- Combined-pack run: biology 16,686 ms, Berlin 2,771 ms inside the pipeline, excluding server startup/build/hash work. Biology packed four sources, including the same first and fourth titles observed on the phone. Berlin retained four saved listings. This is not full device parity: vectors are disabled, the backend is desktop, answer seed is fixed at 17, and output is non-streaming. App token-count/first-token metrics are not comparable; desktop server usage/timings are retained separately.
- The biology answer with retrieved passages incorrectly said mitosis has two divisions and copied prompt instructions. The model-only run (4,447 ms) avoided those specific failures but still oversimplified gamete formation. These are development observations, not accuracy scores or proof that model-only is generally better. The next targeted investigation is evidence/prompt interference, not another unchanged phone run.
- Private reports retain raw model responses, inference requests, candidate passages, packed sources, visible answers, model/database hashes, and source provenance: `build/desktop-evaluation/report.json` and the explicit comparison `build/desktop-evaluation/model-only/report.json`.
- Full ordinary JVM suite: 295 passed, 1 opt-in desktop test skipped, zero failures/errors. The opt-in test also passed with real inference in separate runs. Python suites: 50 passed (30 scripts, 12 pack-tool, 6 benchmark, 2 tools). Focused static review found no blocker; startup-error provenance and lifecycle regression tests were added following its minor findings. Android product code was unchanged by this harness work.

## Independent catalog development follow-up

- Added explicit **Refresh collections** in Setup and Library, backed by the bundled catalog and an atomic app-private cache. Construction and screen rendering do not fetch. Refresh accepts at most 1 MiB / 500 entries, validates before replacement, and preserves the previous list after failures. Downloads still require a separate action; installed packs are not deleted by catalog refresh. Active transfers retain their original displayed size and Cancel control across changed/removed listings.
- The configured HTTPS endpoint uses the canonical `app/src/main/assets/knowledge/catalog.json` on `0x94t3z/fieldatlas` main. Read-only remote metadata confirmed that repository/default branch. **The endpoint returned HTTP 404 during this check.** No publication occurred; live discovery remains blocked until the file is available there. The bundled/cache fallback is tested, but successful public refresh is not yet demonstrated.
- New-topic integration passed on desktop using a tiny local mineralogy fapack: real archive import, registry, SQLite keyword retrieval, prompt citation mapping, enable/disable/removal, compatible fixture-vector retrieval, and incompatible-encoder fallback. No model, network, or large pack download was used. Synthetic encoder vectors prove pipeline behavior, not neural retrieval quality or phone performance.
- Encoder identity now travels with vector requests and is checked under the encoder lock at actual encoding time. Only the implemented normalized int8-symmetric-per-vector / chunk_vectors layout is used for vectors; incompatible layouts remain keyword-only. This is not arbitrary encoder/model support.
- Verification: 324 ordinary JVM tests passed, two opt-in desktop tests skipped, zero failures/errors. The new-topic desktop fixture passed separately. Android instrumentation tests compiled; debug APK assembly passed. Python scripts: 30 passed. UI instrumentation was **not executed** and no APK was installed. Device source tapping, refresh/navigation behavior, and zero attempted research-network requests still need validation on the final candidate.
- Fresh scoped review identified two P2 issues (active-transfer UI disappearing on refresh; encoder identity changing between retrieval and encoding). Both received test-first fixes; the final unit suite and desktop fixture passed. The snapshot test validates catalog selection/immutability rather than a full network transfer; full transfer-boundary coverage remains pending. No unrelated dirty changes were reviewed as part of this scope.
- **Storage release blocker:** existing quota checks use registered payload bytes, not the complete APK + app data + cache + temporary download/extraction footprint, and do not reserve a shared budget across provisioning operations. The catalog change does not establish the bounty's total 50 GB guarantee. Per the approved scope, a cross-path storage-budget redesign requires a separate follow-up rather than silently expanding this change. Historical compliance `pass` entries are not approval of this candidate.
- New debug APK packaging audit passed (ARM64, no prohibited service/client dependencies detected), 174,830,870 bytes, SHA-256 `b1bfdb3bd99dcadd7f2737e19456a912a31b6ce50d4bd670e8b23c881f7d6fef`. This artifact was not installed. Packaging checks do not prove network behavior.
- No commit, push, public release, phone install, model/pack download, or broader UI redesign occurred. Before release: resolve the quota gap, publish/verify the catalog only with authority, finish UI polish, and run current device/resource/quality/signing checks. Kenny's supplied clarification supports explicit provisioning while requiring full offline function; it does not establish final bounty acceptance or the quality threshold.

## Desktop evidence/prompt follow-up

- Simplified general-answer instructions and moved the question after the evidence. Added a topic-independent overview relevance heuristic, retaining source-specific questions on the ordinary path. Tightened planner-synonym rescue for detailed questions. Removed `have`, `has`, and `had` from keyword terms after tracing a seasons query to the false prefix match `have` → `Haven` in Earth Haven Farm.
- Reused the saved model and Biology/Travel databases, seed 17, and six questions selected before these changes. Private before/after reports are `build/desktop-evaluation/before/report.json` and `build/desktop-evaluation/after/report.json`. These are development cases, not unseen validation or a six-out-of-six accuracy score. The canonical 18-question benchmark was not changed.
- Final observations: mitosis/meiosis no longer copied instructions or assigned two divisions to mitosis; unrelated evidence was rejected and the answer was explicitly labelled unverified model knowledge. Batteries/capacitors likewise fell back to model knowledge and recovered the chemical-versus-electric-field distinction. Seasons rejected all four tangential sources and gave an axial-tilt explanation without the earlier Australia/northern-hemisphere error. Senescence retained five passages, but its unverified explanation still treats cell death too narrowly and overgeneralizes harmful effects; this remains a quality concern.
- Berlin retained the same four cited, unranked, potentially stale saved listings. The fictional-city response invented no venues and no longer suggested online directories. Neither observation establishes current venue accuracy.
- Final pipeline times in question order were 23,067 / 12,946 / 7,169 / 5,573 / 2,464 / 13,422 ms. Latency varied; no overall speed improvement is claimed. Desktop keyword-only, non-streaming limitations above still apply. No phone performance or vector-retrieval claim follows from this comparison.
- Verification: 305 ordinary JVM tests passed, one opt-in desktop test skipped, zero failures/errors; Android instrumentation code compiled. All six real-inference desktop cases completed separately, without an automatic quality score. Python suites: 50 passed. Focused review found no blocker in the scoped changes. Regressions cover incidental study matches, source-specific requests, singular/plural forms, appositives/acronyms, non-English fallback, planner rescue, and the Haven prefix collision.
- The overview gate is an English-oriented precision heuristic, not semantic verification. Its closed predicate list and weak language detection can reject useful passages or admit irrelevant ones. No topic-specific answers were hardcoded. A more prescriptive prompt variant was rejected after actual inference worsened the capacitor explanation.
- Manual factual checks used [NASA's seasons explanation](https://spaceplace.nasa.gov/seasons/en/), [NHGRI's meiosis glossary](https://www.genome.gov/genetics-glossary/Meiosis), and [NIA's senescence explanation](https://www.nia.nih.gov/news/does-cellular-senescence-hold-secrets-healthier-aging). These external references were for review, not supplied to the offline model.
- No model or knowledge downloads, UI changes, APK rebuild/install, commit, push, or release occurred in this follow-up. The installed build remains the earlier candidate. Release readiness remains unproven: these known cases improved, but model factual quality, broader retrieval coverage, and device validation remain separate gates.

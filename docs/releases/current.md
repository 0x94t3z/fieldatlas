# Field Atlas 1.5.0

A question about places to eat is now answered from your saved listings in about a second, the search result shows
before the model has finished, and a model that is too slow for the phone is stopped instead of running for an hour.
Field Atlas answers questions on your Android phone without an internet connection; 1.5.0 follows a tester's report of
3 and 4 December, whose question about restaurants in a small town was still being answered after 73 minutes.

## What's new

- **Places are listed without waiting for the model.** "Vegan restaurants in Haparanda" and "chinese restaurants in
  Haparanda" waited for the model in 1.4.11. Restaurants, cafés and bars in a named town are now read straight from the
  saved listings, also when the question names a cuisine or a food: "restaurants in Haparanda that serve salads",
  "where can I get falafel in Haparanda", "best pizza in Rome". About 100 foods and drinks are known by name; another
  food is looked up in the Encyclopedia.
- **A plain answer when nothing is listed.** Where no saved listing matches, the answer says so and shows the town's
  places to eat, instead of a model's guess. With no place collection on the phone, it says that and names the
  collections to add.
- **"In short", after the list.** With the reader model, a short note is written under a list of places once the list
  is on screen. Every sentence of it is checked against the listing of the place it names: its numbers, its address,
  its street, and "vegan" for the place itself only where the listing says fully vegan. A sentence that fails is
  dropped, and the card says "Nothing to add from these listings." when none is left. A bar shows how far the model
  has read. Lists of hospitals, pharmacies and other essentials get no note.
- **A reader model is the default.** Setup now recommends the Qwen3.5 2B reader on every phone: Qwen3.5 2B trained
  to answer from the passages it is given, cite them, and say plainly when they do not answer. It won the
  [reader bounty](../fieldtest/reader/bounty-45-results.md), answering 86.8% of 68 sealed questions correctly against
  36.8% for Qwen3.5 2B. Until 1.4.11 a phone with 12 GB of memory was offered Qwen3.5 4B first; the 4B and Qwen3.5 2B
  stay in the list, and a phone keeps the model it has.
- **You can ask while the model loads.** Start no longer waits for the model. It is loaded when a question needs it,
  with a bar for the load and for the time a model spends working an answer out before it writes; answers that
  need no model show at once.
- **What the app is reading can be opened.** The best match and the sources listed while an answer is prepared open
  the whole passage when tapped.
- **Stop works while the model reads.** Stop was heard only between steps of the model's reading, so with a model too
  large for the phone it did nothing. It is now heard inside each step, as is the guard that ends an answer after
  three minutes without progress.
- **A slow model is stopped.** A model that has written nothing after 5 minutes is stopped, and the page shows the
  closest passage the search found, marked as not a written answer. A model still writing after 15 minutes is stopped
  and its answer is marked unfinished.
- **A phone still on Gemma 4 26B moves to an offered model.** Gemma has not been offered since 1.4.3 because it stalls
  on phones, but a phone that had it kept using it. Where an offered model is installed, the app now uses that and says
  so; otherwise a line in Library asks you to download one. You can switch back.
- **"With vegan options".** A list of places tagged as serving vegan options is no longer headed "vegan restaurants".
- **Mathematics: Elementary algebra.** A new collection, OpenStax Elementary Algebra 2e in 10 chapters (2.0 MB),
  built by a contributor. Textbook passages are now kept out of answers to questions that are not about maths.
- **Updates from inside the app.** More has "Check for updates". When a newer release is published, the app offers
  to download it from GitHub and checks the file before Android installs it. Nothing is checked in the background.
- **Mathematics: Introductory statistics** is in the built-in list, and a question that asks for a formula by name
  finds it in a textbook collection.

## How it was checked

Our own checks, not an independent score.

- The reader's notes were read against their listings on 36 place questions, three runs each. The first reading found
  a restaurant given its neighbour's address, a place with vegan options called a vegan restaurant, and a misspelled
  street. The checks were tightened until none of the 71 notes shown had such a mistake.
- The same 66 questions gave the same answers, word for word, before and after the time limit was added.
- On a 12 GB Android emulator: the place questions above answered in about a second; Stop ended a run in about a
  second; a model stopped in the middle of reading left the next question free to use it.
- A model of about one billion parameters was measured, as the report suggested: the published Qwen3.5 0.8B answered
  22.1% of the sealed reader questions correctly, so it is not offered ([details](../../MODELS.md)).
- The app's tests, the release checks and the Python and website suites pass.

## Good to know

- **Not tested on a real phone.** Everything above was checked on an emulator. The reader has not been timed on a
  phone, and the 5 and 15 minute limits were seen only with shortened limits in a test build.
- **The report's own setup was not reproduced.** No model too large for its phone was run, so the fixes for Stop and
  for the 73-minute answer are shown by tests and on the emulator, not on that phone.
- **Places are found by their words and tags, not by meaning.** "Somewhere light for lunch" does not find a place
  whose listing says "salads".
- **The note under a list is the model's.** The checks compare it with the listings; they do not make the listings
  right. Hours and tags can be out of date.
- **The reader answers only from your saved passages.** Where none answers, it says so. Qwen3.5 2B and 4B, which also
  answer from what they know, stay available.
- **A slow phone with a long file.** An answer that would have arrived after more than 5 minutes is now replaced by
  the closest passage.
- **Answers can be wrong.** Nothing here is medical advice. In an emergency, call your local emergency number.

## Install

1. Download `fieldatlas.apk` below (Android 13 or later, arm64). `fieldatlas.apk.sha256` lets you check it.
2. Open it and allow the installation. It updates 1.4.11 and keeps your data.

## More detail

- [1.4.11 release notes](field-atlas-1.4.11.md)
- [Every change since 1.4.11](https://github.com/0x94t3z/fieldatlas/compare/v1.4.11...v1.5.0)
- [Install guide](../installation.md)

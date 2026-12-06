# Field Atlas 1.5.0: full notes

A question about places to eat is now answered from your saved listings in about a second, the search result shows
before the model has finished, and a model that is too slow for the phone is stopped instead of running for an hour.
Field Atlas answers questions on your Android phone without an internet connection; 1.5.0 follows a tester's report of
3 and 4 December, whose question about restaurants in a small town was still being answered after 73 minutes.

## What's new

- **Places are listed without waiting for the model.** "Vegan restaurants in Haparanda" and "chinese restaurants in
  Haparanda" waited for the model in 1.4.11. Restaurants, cafés and bars in a named town are now read straight from the
  saved listings, also when the question names a cuisine or a food: "restaurants in Haparanda that serve salads",
  "where can I get falafel in Haparanda", "best pizza in Rome", and essentials asked for plainly: "ATMs in Tokyo",
  "train station in Kiruna". About 100 foods and drinks are known by name; another food is looked up in the
  Encyclopedia. A question that names a medicine, a doctor, a ferry or a food without asking for a place ("which
  medicine should I take for a headache?", "best wine in France") goes to the model as before.
- **A plain answer when nothing is listed.** Where no saved listing matches a request for places to eat or stay, or for
  an essential in a town the collections know, the answer says so and shows the town's places to eat, instead of a
  model's guess. With no place collection on the phone, it says that and names the collections to add. Someone hurt
  who asks for a hospital no listing names gets the first-aid answer, not only that nothing is listed.
- **"In short", after the list.** With the reader model, a short note is written under a list of places once the list
  is on screen. Every sentence of it is checked against the listing of the place it names: its numbers and opening
  times, its address, its street, the foods and cuisines it names, and "vegan" for the place itself only where the
  listing says fully vegan; every place a sentence names must be one it cites. A sentence that fails is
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
- **Stop works while the model reads.** A prompt is read in one long step, and Stop reached the model only after that
  step had ended, so on a slow phone it did nothing for minutes, and the next question waited too. Stop now reaches the
  model as soon as it is pressed, and the model stops at its next batch.
- **A slow model is stopped.** A model that has not begun its answer after 5 minutes is stopped, and the page shows the
  closest passage the search found, marked as not a written answer. A model still working after 15 minutes is stopped
  and its answer is marked unfinished. Time spent loading the model is not counted, up to 10 minutes; a load that runs
  longer counts, so a load that never ends still ends the question.
- **Everyday health questions are not told to call an emergency number.** "Why is my eye twitching?", "is my rash an
  allergy or eczema?", "how do I know if a cut is infected?" and "is my headache a migraine or a tension headache?"
  opened with "Call your local emergency number now", the last one above the altitude sickness guide. A question that
  asks what something is gets an answer; one that describes a life threat or something swallowed still gets the call
  line, and "should I worry" questions are still treated as urgent. The altitude and carbon monoxide guides now need a
  height, or something burning or a closed space, before they are shown for a headache or nausea.
- **No home tests the model made up.** Where no saved source covers a health question, a way to tell conditions apart
  at home that the model wrote itself is removed from its answer: a headache answer had told the reader to pinch between
  the eyebrows to tell a migraine. Sentences that send you to a doctor stay.
- **An answer keeps going with the screen off.** The phone now stays awake while an answer is being written, and only
  then, so turning the screen off no longer pauses it on phones that let apps work in the background.
- **Some phones pause answers when you switch apps.** On a 4 GB test phone, the phone's own power manager froze Field
  Atlas a few seconds after it left the screen, and the answer stopped until the app was opened again. The app cannot
  prevent this. It now notices it, and on such a phone the line under an answer in progress says to keep Field Atlas
  open instead of promising that it keeps going.
- **The app asks to show notifications.** Android 13 and later hide an app's notifications until it is allowed to post
  them, and Field Atlas never asked, so the line saying an answer or a download was still running was never seen. It
  now asks once, when the first answer or download starts.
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
- Three independent reviews of the code before this build. The first found that ordinary questions naming a medicine,
  a ferry or a food were answered "No saved place listing matches this", that Stop did not reach a model reading its
  prompt, and that some wrong statements passed the note checks. The second, of the fixes, found that a first version
  stopped treating "I need a pharmacy in Lisbon" and past-tense emergencies ("my wallet was stolen, is there a police
  station in Rome") as requests, and that a model load that never ended was no longer timed out. All were fixed.
- 77 questions were asked of 1.4.11, of the first 1.5.0 build and of this one: none of the 47 that ask for no place now
  ends without an answer (the first build: 16), and every place request still gets its list. About 400 more questions
  were checked for how they are routed, and the earlier sets of 108, 30 and 22 answers are unchanged, word for word.
- 30 everyday health questions were asked with no collection installed, of 1.5.0 and of this build: 6 that opened
  with "Call your local emergency number now" get an answer, "is my ankle sprained or broken?" keeps its guide under
  "if this is an emergency", and the other 23 are routed as before. The change to
  which questions count as first aid was checked against about 8,400 questions labelled urgent or not; none of the
  urgent ones lost the call line.
- On a 12 GB Android emulator with Qwen3.5 4B: Stop pressed while the model read its prompt left the page idle within
  about 3 seconds, and the next question started at once. The place questions above answered in about a second.
- On a 4 GB phone with Android 16, with the reader and the travel guides imported from files: answers cited their
  guides, the first in 2 minutes 38 seconds while the model loaded and later ones in about 45 seconds. The phone froze
  the app a few seconds after it left the screen, whatever the app did; after that, the line under an answer in progress
  said to keep the app open. The notification question came once, at the first answer.
- A model of about one billion parameters was measured, as the report suggested: the published Qwen3.5 0.8B answered
  22.1% of the sealed reader questions correctly, so it is not offered ([details](../../MODELS.md)).
- The app's tests, the release checks and the Python and website suites pass.

## Good to know

- **Tested briefly on one real phone.** A 4 GB phone ran the reader with collections imported from files: the first
  answer took 2 min 38 s while the model loaded, later ones about 45 s. Everything else was checked on an emulator,
  and the 5 and 15 minute limits were seen only with shortened limits in tests.
- **This is build 35.** Builds 33 and 34 of 1.5.0 were published first; build 35 replaces them with the fixes above. In
  1.5.0, More, "Check for updates" offers it.
- **The report's own setup was not reproduced.** No model too large for its phone was run, so the fixes for Stop and
  for the 73-minute answer are shown by tests and on the emulator, not on that phone.
- **Places are found by their words and tags, not by meaning.** "Somewhere light for lunch" does not find a place
  whose listing says "salads".
- **The note under a list is the model's.** The checks compare it with the listings; they do not make the listings
  right. Hours and tags can be out of date.
- **The reader answers only from your saved passages.** Where none answers, it says so. Qwen3.5 2B and 4B, which also
  answer from what they know, stay available.
- **A slow phone with a long file.** An answer whose model has not begun after 5 minutes is replaced by the closest
  passage.
- **Answers can be wrong.** Nothing here is medical advice. In an emergency, call your local emergency number.

## Install

1. Download `fieldatlas.apk` below (Android 13 or later, arm64). `fieldatlas.apk.sha256` lets you check it.
2. Open it and allow the installation. It updates 1.4.11 or an earlier build of 1.5.0 and keeps your data.

## More detail

- [1.4.11 release notes](field-atlas-1.4.11.md)
- [Every change since 1.4.11](https://github.com/0x94t3z/fieldatlas/compare/v1.4.11...v1.5.0)
- [Install guide](../installation.md)

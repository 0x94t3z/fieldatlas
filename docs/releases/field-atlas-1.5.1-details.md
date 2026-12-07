# Field Atlas 1.5.1: full notes

Version 1.5.1 (versionCode 36), released 7 December 2026. It follows 1.5.0 build 35.

## Water questions without a call line

The water guide (CDC, "Making water safe to drink") opened with "If this is an emergency, call your local
emergency number" even when the question was about getting water ready, such as "How do I make water safe to
drink?". The guide is now shown without a call line when the question is about preparing water and nothing
is wrong. A question about someone who drank unsafe water and is ill, or about being stranded without water,
keeps the call line. When no call line is shown, the answer opens with the app's note that the guide is
shown as published, and read aloud starts there.

## Travel guides with their full text

The travel guides collection is built from the English Wikivoyage dump of 1 September 2026. The first build
left out the text of templates it did not know, so sentences lost words: "declared a in 1996" for "declared
a UNESCO World Heritage Site in 1996", and missing road numbers, distances, temperatures, opening times and
prices. The builder now writes these out. Templates with no reading text, such as pronunciation and map
markers, are still left out.

The rebuilt collection is Travel guides `2026.12.07-leviathan` (31,674 guides, 363,882 passages,
289,935,325 bytes). Its search by meaning add-on was rebuilt to match as `2026.12.07`, because an add-on
reads the passages of one exact edition. Both are listed in the app's catalog, so 1.5.0 offers them as well.
Sizes and SHA-256 sums are in [DATASETS.md](../../DATASETS.md).

## How it was checked

- 1,935 unit tests and lint pass; the APK passes the offline packaging audit and is signed with the public
  release certificate.
- On an Android emulator, 1.5.1 was installed over 1.5.0 build 35 with its data kept. "How do I make water
  safe to drink?" showed the CDC guide with no call line; "my child drank water from a stream and now has
  bloody diarrhea" opened with "Call your local emergency number now".
- With the rebuilt travel guides imported, a question about Porto cited the guide's overview with "declared
  a UNESCO World Heritage Site in 1996", and a question worded differently from the guide ("is faucet water
  ok to drink in hanoi") found the guide's Drink section through the search by meaning add-on.
- In the rebuilt guides, sentences ending in a dangling "declared a" or "listed as a" went from 61 to none.

# Field Atlas 1.5.0

Field Atlas answers questions on your Android phone without an internet connection. This release makes it
faster and stops a slow model from running for an hour, after a tester waited 73 minutes for a list of
restaurants.

## What's new

- **Places in about a second.** Ask for restaurants, cafés, a cuisine or an ATM in a town and the list comes
  straight from your saved listings, without waiting for the model. If nothing is listed, it says so.
- **A short note under the list.** The reader model adds a few lines about the places. Every line is checked
  against the listings, and a line that does not match is dropped.
- **The reader model is the default.** Setup now suggests the Qwen3.5 2B reader, which answers from your saved
  passages and cites them. It won the [reader bounty](../fieldtest/reader/bounty-45-results.md). Your current
  model stays until you change it.
- **Ask while the model loads.** You no longer wait at start, and a bar shows the progress.
- **Stop works right away**, even while the model is still reading.
- **A slow model is stopped.** No answer after 5 minutes: you get the closest passage instead. Still writing
  after 15 minutes: the answer is marked unfinished.
- **Fewer false alarms.** Everyday health questions like "why is my eye twitching?" no longer start with
  "Call your local emergency number now". Real emergencies still do.
- **The screen can go off.** The answer keeps going on phones that let apps work in the background. Some
  phones pause apps that are off screen; on those, the app tells you to keep it open.
- **Notifications.** The app asks once, so you can see when an answer or download is still running.
- **Check for updates** in More downloads a new release from GitHub and checks the file first.
- **New collection:** Mathematics: Elementary algebra, made by a contributor. Introductory statistics is in
  the list too.

## Good to know

- Tested on one real 4 GB phone: the first answer took about 2.5 minutes while the model loaded, later ones
  about 45 seconds. Everything else was checked on an emulator.
- This is build 35. It replaces builds 33 and 34 of 1.5.0.
- Answers can be wrong. Nothing here is medical advice. In an emergency, call your local emergency number.

## Install

1. Download `fieldatlas.apk` below (Android 13 or later, arm64). `fieldatlas.apk.sha256` lets you check it.
2. Open it and allow the installation. It updates 1.4.11 or an earlier build of 1.5.0 and keeps your data.

## More detail

- [Full notes and how it was checked](field-atlas-1.5.0-details.md)
- [Every change since 1.4.11](https://github.com/0x94t3z/fieldatlas/compare/v1.4.11...v1.5.0)
- [Install guide](../installation.md)

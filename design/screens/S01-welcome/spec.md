---
id: S01
name: Welcome
purpose: Learn what Glose does, accept the recording-consent reminder, allow the microphone and download a speech model
size: 390x844
---

## Content and actions
- Mark, headline "Understand every word you hear.", one-line explanation.
- "Stays on your phone" card: audio, transcripts and voices stay local; the speech model is the only download.
- Consent card: recording rules depend on where you are; Glose does not decide them. Switch "Remind me each time I start recording" (on by default; same setting as S07).
- "I understand, continue" leads to the system microphone prompt, then to the model step (states/model.html), then to S02.
- Model step: Base (142 MB, recommended) or Small (466 MB); download progress; Wi-Fi only. "Start using Glose" is enabled straight away: recordings made before the download finishes are transcribed when it completes.

## States
- Main (screen.html): welcome and consent, step 1 of 3.
- Microphone denied (states/mic-denied.html): explains why, "Open phone settings", "Not now" (goes on to the model step; Record then shows this screen again).
- Model download (states/model.html): choice plus progress. Download failure shows "Download stopped. Try again" in the progress card.

## Notes and open questions
- Model sizes and times are estimates to confirm on a real device; copy must be updated with measured figures.
- Consent is a reminder only, worded so it never claims what the law is.

## Change log
- First version, from the approved brief.
- New mark (waveform with highlighter) replaces the speech bubble (owner feedback).

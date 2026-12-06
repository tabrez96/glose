---
id: S04
name: Transcript
purpose: Read the transcript, listen to any part of it, fix speakers and send it to an AI
size: 390x844
---

## Content and actions
- Title (context line), date, length. Chips: mode and speakers.
- Segments: speaker avatar and name with role, timestamp, text. Vocabulary-hint words are highlighted.
- Tap a segment: plays the audio from its start; the segment being played is outlined in amber and the list follows playback.
- Long-press a segment: "Who said this?" sheet (states/fix-speaker.html) to change its speaker. Edit text from the same menu.
- Bottom player: play/pause, position, length.
- "Send to AI": S05.
- Overflow: Edit details, Name speakers (S08), Export text ("Name (role): text"), Delete recording.

## States
- Dark (states/dark.html): follows the phone's dark setting. Player Pause icon made smaller.
- Ready (screen.html).
- Transcribing (states/transcribing.html): progress, time left, first segments as they arrive; audio can be played; Send to AI disabled.
- Failed (states/error.html): recording safe, "Try again", battery-settings tip.
- Fix speaker (states/fix-speaker.html).
- Before speakers are named, segments show "Speaker 1", "Speaker 2" in grey.

## Notes and open questions
- Speaker labels (M2) appear only once diarization exists; in M1 segments show no speaker row.

## Change log
- First version, from the approved brief.
- Dark state added; player Pause icon reduced (owner feedback).

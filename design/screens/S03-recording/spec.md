---
id: S03
name: Recording
purpose: Record a conversation and tell Glose what it is about
size: 390x844
---

## Content and actions
- Status "Recording" in red, large timer, live level bars.
- Context line (optional, one line): used as the recording title and in the prompt.
- Mode chips: Learn (default, or the mode marked default in S07), Meeting, custom modes.
- Words to listen for (optional): per-recording vocabulary hint, prefilled from the global list in S07.
- Pause / Stop and save. Stop saves and returns to S02 where transcription starts. Chevron at top minimises to S02; the foreground notification shows the timer, Pause and Stop.

## States
- Recording (screen.html).
- Consent reminder (states/consent-reminder.html): bottom sheet before recording starts, "Yes, start recording", "Cancel", "Don't remind me again".
- Paused for a call (states/interrupted.html): recording pauses automatically when a phone call starts; everything so far is saved; Resume or Stop and save.
- Microphone denied: S01 states/mic-denied.html.

## Notes and open questions
- Context, mode and words can be changed during or after recording (S04 overflow menu: "Edit details").
- Tile and widget start recording straight away with the default mode; the consent reminder then shows as a notification action rather than a sheet.

## Change log
- First version, from the approved brief.

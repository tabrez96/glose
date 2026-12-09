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
- Pause (56 px round button, small two-bar icon, label "Pause") / Stop and save (80 px red, label "Stop and save"). Stop saves and returns to S02 where transcription starts. Chevron at top minimises to S02; the foreground notification shows the timer, Pause and Stop.

## States
- Recording (screen.html).
- Consent reminder (states/consent-reminder.html): bottom sheet before recording starts, "Yes, start recording", "Cancel", "Don't remind me again".
- Paused for a call (states/interrupted.html): recording pauses automatically when a phone call starts; everything so far is saved; Resume or Stop and save.
- Notification (states/notification.html): appears the moment recording starts and stays until it stops: timer, mode, Pause, Stop and save; tapping it opens S03.
- Dark (states/dark.html): follows the phone's dark setting.
- Microphone denied: S01 states/mic-denied.html.

## Notes and open questions
- Tapping Record starts recording immediately (after the consent sheet, if it is on); nothing has to be filled in first. Full sequence in ux.md, Key flows, Record.
- Context, mode and words can be changed during or after recording (S04 overflow menu: "Edit details").
- Tile and widget start recording straight away with the default mode; the consent reminder then shows as a notification action rather than a sheet.

## Change log
- First version, from the approved brief.
- Pause button made smaller with a drawn icon and labels under both controls; notification and dark states added; record sequence spelled out (owner feedback).

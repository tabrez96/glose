---
id: S02
name: Recordings
purpose: See every recording, its status, and start a new one
size: 390x844
---

## Content and actions
- List grouped by date (Today, This week, Earlier). Each card: title (from the context line, else date and time), time, length, mode, number of speakers, status chip.
- Status chips: Ready (green), Transcribing N% (amber, with progress bar), "Name N new voice(s)" (violet, opens S08), Failed (red, opens S04 error).
- Ready cards show a one-line excerpt with highlighted words from the vocabulary hint.
- Tap a card: S04. Search icon filters by title and transcript text.
- Record button (bottom right, red): S03 (after the consent sheet if the reminder is on).
- Bottom navigation: Recordings (S02), People (S09), Settings (S07).

## States
- Dark (states/dark.html): follows the phone's dark setting.
- Main (screen.html): four recordings in different states.
- Empty (states/empty.html): mark, first-recording invitation, mention of the Quick Settings tile.
- Loading: list skeleton for under 300 ms; normally not seen (local data).

## Notes and open questions
- Record is a large extended button so it is easy to hit by thumb and stands apart from navigation.

## Change log
- First version, from the approved brief.
- Dark state added (owner feedback: themes follow the device); new mark in the empty state.

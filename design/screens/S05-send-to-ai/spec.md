---
id: S05
name: Send to AI
purpose: Build the request for an AI and share or copy it
size: 390x844
---

## Content and actions
- Bottom sheet over S04. Mode chips (switching rebuilds the preview).
- Preview of the full request: mode template filled with context, speakers ("Name (role)") and transcript; scrollable.
- Length line (minutes and words).
- Copy: copies to clipboard, shows a snackbar (states/copied.html). Share…: system share sheet with the text.

## States
- Ready (screen.html). Copied (states/copied.html). If the transcript is not ready, S04 does not open this sheet.

## Notes and open questions
- Very long transcripts: no splitting in the MVP; the length line helps the user judge if their AI accepts it.

## Change log
- First version, from the approved brief.

---
id: S10
name: Tile and widget
purpose: Start and stop recording in one tap from outside the app
size: 390x844
---

## Content and actions
- Quick Settings tile "Glose": ready (single-colour five-bar icon, "Tap to record") and recording (red, timer, "tap to stop").
- Android home-screen widget, 4x1: mark, last recording and its status, red record button (white dot). While recording: "Recording · 12:47", red stop button (white square); tapping the text opens S03.
- Android home-screen widget, 2x2: large red record button with "Record"; while recording it shows the timer and the stop square, like the 4x1.
- The tile and both widgets start recording straight away with the default mode and no context; details can be added on S03 while recording or later on S04. If the consent reminder is on, it shows as a notification action, so recording is never delayed.

## States
- All in screen.html: tile ready and recording; 4x1 widget light, dark and recording; 2x2 widget light and dark.
- Widgets follow the phone's light or dark setting (colours in ux.md, Themes).

## Notes and open questions
- Illustration of system surfaces, not an app screen.
- Nothing phones get their own widget in their own style (S11); this widget still works on them.

## Change log
- First version, from the approved brief.
- New mark; dark widgets and a 2x2 widget added; tile icon is now the five bars (owner feedback).

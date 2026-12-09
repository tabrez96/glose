---
id: S11
name: Nothing Phone widget
purpose: One-tap recording from the home screen of a Nothing phone, in Nothing's style
size: 390x844
---

## Content and actions
- A 2x2 home-screen widget styled to match Nothing's own widgets: plain black (dark) or white (light) card, dot-matrix figures, monospace capitals, red as the only colour.
- Ready: "GLOSE" in dot-matrix at the top left, "READY" at the top right, a ringed record button with a red dot in the centre, "TAP TO RECORD" at the bottom. Tapping starts recording with the default mode, exactly like S10.
- Recording: red dot and "REC" at the top right, the timer in large dot-matrix figures (unlit dots shown faintly behind them), a round stop button. Tapping stop saves and transcription starts (S02); tapping elsewhere opens S03.
- Offered in the widget picker as a separate widget, "Glose (Nothing style)", alongside the S10 widgets, so it can be used on any phone.

## States
- All in screen.html: dark ready, dark recording, light ready, light recording. It follows the phone's light or dark setting.

## Notes and open questions
- The timer updates once a second on the widget; TalkBack reads it as "Recording, 12 minutes 47 seconds" only when focused.
- Dot-matrix figures are drawn by the widget itself (no font file), so no extra dependency is needed.
- Open: lighting the Glyph interface on the back of Nothing phones while recording. Not designed; it would need Nothing's developer kit, a new dependency.

## Change log
- First version, added at the owner's request for a separate Nothing Phone widget.

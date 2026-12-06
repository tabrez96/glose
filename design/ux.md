# Glose: UX spec

## Users and primary jobs
People who sit in conversations full of unfamiliar terms (specialist meetings, technical talks, advisers, medical appointments, a new job) and want to understand them afterwards. Privacy-minded: nothing leaves the phone except the speech-model download.
1. Record a conversation quickly, even from outside the app.
2. Get an on-device transcript, listen back to any part of it, and know who said what.
3. Turn it into a request an AI can answer with explanations of the jargon (Learn), or a meeting summary (Meeting), or a custom brief.

## Information architecture
Phone, portrait, 390x844 reference. Bottom navigation with three destinations.
- S01 Welcome: first run only (consent reminder, microphone, speech model).
- S02 Recordings (tab, home) → S03 Recording, S04 Transcript, S08 Name speakers.
- S04 Transcript → S05 Send to AI (sheet), S08 Name speakers, speaker fix sheet.
- S07 Settings (tab) → S06 Mode editor, S09 People.
- S09 People (tab).
- S10 Quick Settings tile and Android home-screen widgets (system surfaces) → S03.
- S11 Nothing Phone widget (system surface, Nothing design language) → S03.

The app follows the phone's light or dark setting; there is no separate theme switch. Dark versions: S02, S03 and S04 `states/dark.html`, widgets on S10 and S11.

Milestones: M1 = S01–S07, S10, S11. M2 adds S08 and speaker labels on S04/S05. M3 adds recognised voices on S08 and S09. M4 (API keys, glossary, flashcards) is optional and not designed yet.

## Key flows
**First run.** S01 welcome and consent reminder → system microphone prompt (denied: S01 mic-denied) → S01 model step (Base or Small; downloads on Wi-Fi in the background) → S02 empty.

**Record.** What happens when you tap Record:
1. S02 Record (or the S10 tile or widget, or the S11 widget).
2. If the consent reminder is on: the S03 consent-reminder sheet. "Yes, start recording" continues; Cancel returns to S02. From the tile or a widget the reminder shows as a notification action instead, so recording is never delayed.
3. Recording starts at once and S03 opens with the timer running. A notification appears straight away (S03 notification) with the timer, Pause and Stop and save; recording carries on with the screen off or in another app.
4. While it records, you can optionally type what it is about, pick a mode and add words to listen for. All three can also be changed later on S04.
5. A phone call pauses it automatically (S03 interrupted); Resume continues the same recording.
6. Stop and save → back to S02, where the card shows "Transcribing N%". Transcription runs in the background; you can close the app.

**Read and listen.** S02 card → S04 transcript; tap a segment to hear it; long-press to fix the speaker or edit text.

**Name speakers (M2/M3).** After transcription, S02 card shows "Name N new voices" → S08: known voices already labelled; play 3 clips per new voice, type name and role → Save → S04 shows names.

**Send to AI.** S04 Send to AI → S05: pick mode, check the preview → Copy or Share… into the user's AI app.

**Modes.** S07 Modes → S06: edit instructions with the context, speakers and transcript tags; set default; + New mode for custom ones.

**Forget a person (M3).** S09 → person menu → Forget → confirm (S09 forget) → voiceprint and name deleted, segments revert to "Speaker N".

## Design system
**Colours**
| Token | Hex | Use |
|---|---|---|
| Ink | #1D2440 | Body text |
| Navy | #1D2B4F | Primary buttons, selected chips, mark |
| Paper | #FBF8F3 | App background |
| Surface | #FFFFFF | Cards, sheets |
| Line | #E6E0D6 | Card borders, dividers |
| Muted | #5B6178 | Secondary text (7:1 on Paper) |
| Highlighter | #F2B544 | Brand accent, playing segment, highlighted jargon border |
| Highlight soft | #FCEBC4 | Highlighted words, tags, selected nav |
| Record red | #C8442F | Record button, recording state only |
| Danger | #B3261E | Destructive confirm |
| Success soft / text | #DDF1E4 / #14532D | Ready chip |
| Speaker colours | #3B6E8F, #8A5A2B, #6B4FA0, #2F7A5B | Speaker avatars, in order |

**Themes**: light and dark, following the phone's system setting (no in-app switch). Widgets follow it too.
| Token | Light | Dark |
|---|---|---|
| Paper (background) | #FBF8F3 | #14182A |
| Surface (cards, sheets, nav) | #FFFFFF | #1E2338 |
| Line | #E6E0D6 | #343A55 |
| Ink (text) | #1D2440 | #F2EFE8 |
| Muted | #5B6178 | #B7BBCC |
| Primary button / selected chip | Navy #1D2B4F, white text | Highlighter #F2B544, Ink #1D2440 text |
| Highlighted word | #FCEBC4 | #5A4414, text #FFF3D6 |
| Playing segment | #FFF4DA, border #F2B544 | #3A3118, border #F2B544 |
| Neutral chip / secondary button fill | #EEF0F6 | #2A3050 |
Record red, Danger and speaker colours are the same in both.

**Type** (Roboto / system sans): Display 56 light (timer), Title 30/22/20 semibold, Body 16, Body small 15 (segments), Caption 13, Label 13 bold uppercase for section headings. Tabular figures for times.

**Spacing and shape**: 4 px grid; screen padding 16; cards radius 16, padding 14x16, 12 apart; buttons 48 high, pill-shaped; sheets radius 24; minimum touch target 48x48.

**Controls**: icon glyphs inside round buttons are about a third of the button's width (Pause on S03: 16 px bars in a 56 px button), with a text label below the main recording controls.

**Nothing Phone widget (S11)**: follows Nothing's look rather than the app's: black #1B1B1D or white cards, dot-matrix figures for the timer, monospace capitals for labels, Record red as the only colour.

**Components**: pill buttons (primary navy, secondary outlined, text, record red), chips (mode, status, speaker, tag), cards, bottom sheet, switch, progress bar, bottom navigation (3 items), extended Record button.

**Highlighting**: words from the vocabulary hint are shown with the soft highlighter background, like a marker pen on paper. It is the product's signature, used only for jargon and the playing segment.

**Tone of voice**: plain, calm, kind. Short sentences, "you", no jargon in the app's own copy (it would be ironic). Errors say what happened, that nothing is lost, and what to do.

**Logo**: a voice waveform of five bars on a navy tile, with an amber highlighter band swiped across the middle three bars (the bars turn navy where the marker covers them, so the waveform stays continuous). It says "the hard part of what was said, marked for you": sound, not chat, and the highlighter that runs through the whole app. `brand/mark.svg` is the app icon (navy tile works on light and dark), the Quick Settings tile and notification icon (single-colour version: the five bars only) and the widget mark; `brand/logo.svg` (mark plus "Glose" with a highlighter stroke under the name) is used on S01 and outside the app. Keep clear space of a quarter of the mark's width; never recolour the highlighter.

## Accessibility
- Text contrast at least 4.5:1 (Ink and Muted on Paper/Surface pass AA; white on Navy and on Record red pass AA).
- Recording state is never colour-only: label "Recording" / "Paused", icon shapes (dot, square, bars).
- Every icon button has a label (Back, Pause, Stop and save, Play clip N, Options for <name>).
- Transcript segments are buttons: tap plays, long-press and the TalkBack actions menu offer "Change speaker" and "Edit text".
- Timer is not announced every second; state changes ("Paused for a phone call") are announced.
- Focus order follows reading order; sheets trap focus and return it to the opener.
- Supports font scaling to 200%: cards grow, nothing is truncated except titles (two lines).

## Open questions
- Measured transcription times and model sizes for Base and Small on a mid-range phone, to replace the estimates in S01.
- Whether very long transcripts need splitting into several requests in S05.
- M4 (API keys, glossary, flashcards) is not designed; it is optional in the brief.
- S11: whether the Nothing widget should also use the Glyph interface (the lights on the back of some Nothing phones) to show that recording is on. Not designed; it needs Nothing's own developer kit, which is a new dependency.

---
id: S06
name: Mode editor
purpose: Edit or create a mode: its name and the instructions sent to the AI
size: 390x844
---

## Content and actions
- Name field (every mode can be renamed).
- Instructions text area with tags context, speakers, transcript (amber chips) that Glose fills in when sending. Buttons insert a missing tag.
- "Use for new recordings" makes it the default mode.
- Save (top right). "Reset to original" for Learn and Meeting; "Delete mode" for custom modes in the same place.
- Opened from S07 (tap a mode or "+ New mode").

## States
- Edit (screen.html). New mode: empty name, instructions prefilled with the three tags and the misheard-terms line.
- Error: saving without the transcript tag shows "Add the transcript tag so the AI gets the conversation." under the field.

## Notes and open questions
- The misheard-terms instruction is part of every shipped template and of the new-mode starter text.

## Change log
- First version, from the approved brief.

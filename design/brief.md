# Glose
Record, transcribe and explain the jargon in your conversations, on-device.

## Problem
People sit in conversations full of unfamiliar terms (specialist meetings, technical talks, advisers, doctors, new-job onboarding) and leave without understanding them. Existing recorders and transcribers produce a transcript or a summary, not an explanation of the concepts. The owner has this problem first-hand. No external demand data has been gathered for this brief; none is claimed. Market evidence is an open point (see Risks).

## Users & buyer
- Primary user: the owner, an individual who attends conversations with unfamiliar vocabulary.
- Likely wider users: students, new hires, anyone in a specialist domain, and privacy-minded people who will not upload audio.
- Buyer: no one at first. Local-first, no backend, no subscription.

## Competition
Not researched for this brief; the following is from general knowledge and must be verified before any positioning claim.
- Cloud transcription/summary apps (Otter-style, Google Recorder, phone-vendor recorders): summaries, not teaching; most are cloud-based or tied to a vendor.
- Generic on-device Whisper apps: transcription only, no speaker memory, no prompt building for learning.
- Gap Glose targets: Learn-mode prompts (terms, explanations, what to learn next), persistent local voiceprints, no account.

## MVP scope
Milestones are sequential; each is finished and checked on a real device before the next.
- M1 Record, transcribe, share:
  - Foreground-service AAC recording; Android 14+ microphone rules; call-interruption handling; first-run consent reminder.
  - Background Whisper transcription (base or small model, downloaded once), editable vocabulary hint, timestamped segments in Room.
  - Transcript viewer; tapping a segment plays its audio.
  - Modes: Learn (default), Meeting, Custom; each an editable prompt template; optional one-line context per recording. The prompt includes the context line and speaker names/roles, and tells the LLM to infer and flag misheard terms.
  - "Send to AI": builds the prompt and shares via share sheet or clipboard (no API key).
  - Quick Settings tile and widget for one-tap recording.
- M2 Speakers: diarization; "N speakers detected" with 3 sample clips each; user enters name and role; per-segment fixes; export as "Name (role): text".
- M3 Voiceprints: embeddings stored locally; known voices labelled automatically, user asked only about new ones; "forget person" deletes the person; voiceprints never uploaded or backed up.
- M4 (optional, may be cut): API providers (Anthropic, OpenAI) with the user's own key in EncryptedSharedPreferences; glossary of terms with flashcards.

## Out of scope
- Any backend, accounts, sync or subscription.
- Cloud transcription.
- iOS and other platforms.
- Deciding the law on recording consent (the app only shows a reminder).
- Any dependency beyond those named, without asking first.

## Pricing hypothesis
Free for the owner; no subscription. If released more widely: free app or one-time purchase, with M4 using the user's own API key so there are no running costs. No pricing evidence exists.

## Success metrics
- Owner uses it on real conversations and returns to the output.
- Transcription runs on the owner's device without crashing on a 1-hour recording (target to confirm on device).
- Speaker labelling needs asking only for new voices (M3).
- Unit tests cover prompt building and speaker matching.
- Network use limited to model download and M4.

## Risks
- Recording consent varies by jurisdiction; the app shows a reminder and does not decide the law. Open point.
- Android 14+ foreground-service and microphone restrictions; OEM background-kill behaviour.
- Whisper on-device speed, battery, heat and storage on mid-range phones; model size for the one-time download.
- Diarization and voiceprint accuracy in noisy, overlapping speech; voiceprints are biometric data and need careful local handling.
- NDK builds of whisper.cpp and sherpa-onnx add native build and maintenance complexity.
- Output quality depends on the user's external LLM; copy-paste workflow adds friction.
- Scope is large for an MVP; M1 alone is the first worthwhile release.
- No demand or competitor evidence beyond the owner's own need.

## Runner-up ideas
None; this is the owner's own idea and no alternatives were researched.

## Added since approval
- Light and dark themes that follow the phone's system setting, including the widgets (added 2026-12-06)
- A separate home-screen widget styled for Nothing phones (dot-matrix, monochrome), alongside the standard Android widgets (added 2026-12-06)


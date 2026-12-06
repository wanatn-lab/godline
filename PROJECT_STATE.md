# Project state — English kaiju update

Updated: 2026-12-05

- Base: `thai-mvp` at commit `94f9b7575e3847eb283492aac16343a8770c984b`.
- English letter and word practice: select one of 11 monsters at the beginning of each letter/word screen and retain it during that screen and configuration changes. Each uses its attack and sound; two new sprites have distinct water-ring and crystal effects.
- Original kaiju retained, two new image-generated kaiju added. Existing reward pool remains unchanged; word practice no longer uses the rewarded form as its lead because the user requested a random lead each round.
- Fixed an existing startup race: `_forms` now initializes before its flow collector can run.
- Debug preview has a separate application ID `com.example.momyishere.kaijupreview`, so it installs alongside the original but starts with separate progress. Release ID and signing remain unchanged.
- Validation: `testDebugUnitTest`, `lintDebug`, and `assembleDebug` passed. An isolated Android 34 emulator installed and opened the app successfully after fixing the startup crash. No actual tablet test and no end-to-end interaction, touch, sound, or visual effect verification were performed.
- `GodLine-Kaiju-preview.apk` is a debug build for review, not a production release. No push or deployment performed.
- Claude review prompt: `Review the uncommitted diff in /Users/nuttnunan/Documents/Child/godline-kaiju-update, especially round randomization, all monster attack effects, saveable state, startup race fix, and preview app ID. Identify actionable bugs without modifying files.`

## Arabic numerals 1–20 — 2026-12-06

- Added a number section to the home page, a 1–20 chooser, Thai spoken names, a replay-audio control, tracing one digit at a time, and a manual next/replay/return screen. The section ends at 20; the child may choose any number and leave and return.
- Number progress uses the separate local DataStore key `number_completed`; the existing clear-all operation clears it. The preview application has independent storage from the original app.
- The number activity accepts completion after tracing mistakes without a warning buzzer, red error marks, or forced retry; it reuses the existing handwriting hints and monster scene.
- Unit tests simulate the paths for every number, verify Thai names, two-digit order, and progress value validation. `testDebugUnitTest`, `lintDebug`, and `assembleDebug` pass.
- Installed and launched the preview on an Android 34 emulator. Touch tracing, persistence across app restart, spoken Thai audio, sound settings, layout in the number activity, and physical tablets were not tested. Thai TTS depends on device voice data; a settings link is shown when unavailable.
- `GodLine-Numbers-preview.apk` is a debug preview, not a production release. No deployment or Git push was performed.
- Claude review prompt: `Review the uncommitted number-practice changes in /Users/nuttnunan/Documents/Child/godline-kaiju-update. Check digit stroke paths and order for 1–20, number progress persistence/reset, Thai TTS lifecycle and availability, Compose navigation and accessibility, and regressions in existing modes. Do not modify files.`

## Number railway chase — 2026-12-06

- Number practice opens a finite 20-number railway journey, with an optional original individual-number chooser. Each journey shuffles 1–20 once and independently chooses one of six scenes (mine, forest, desert, amusement park, volcano or ruins), four routes and three existing kaiju. The same scene, route and kaiju remain for the current journey; a new journey may randomly repeat an earlier selection.
- The child traces on the left; a rendered cart and kaiju follow the full route on the right. The kaiju approaches over 90 seconds per number, with a gentle retry on catch. The timer pauses when the activity is paused or backgrounded. Checkpoints are stored locally on lift, pause, leaving or number completion; clear-all also removes the checkpoint.
- The scenery and child are raster illustrations and the kaiju reuse existing sprites; this is not a 3D model or 3D renderer. The attack indicator and sound differ by kaiju. Visual appearance, touch, speech, checkpoint recovery, lifecycle behavior and tablet performance require device testing.
- `testDebugUnitTest` and `lintDebug` passed, including tests for each number occurring once, valid random selections, invalid checkpoint fields and track/panel bounds. No new APK was built, installed, pushed or deployed. Earlier APK previews do not contain this update.
- Claude review prompt: `Review the uncommitted railway number mode in /Users/nuttnunan/Documents/Child/godline-kaiju-update. Check Compose lifecycle and gesture handling, checkpoints and reset, 1–20 sequence, navigation, timer and gentle retry, TTS, asset rendering and regressions. Do not modify files.`

## Railway sound — 2026-12-06

- Route selection remains random among four fixed layouts at the start of each 20-number journey, and remains stable when resuming; adjacent journeys can randomly repeat.
- A quiet synthesized cart sound plays while tracing advances the cart; a footstep repeats while the kaiju approaches. On catch, the fire kaiju uses the existing fire sound while the other two use their own existing power sounds. The effects are separate from spoken numbers and can be muted using the new in-game effects control. Pausing, backgrounding and leaving stop active effects.
- `testDebugUnitTest` and `lintDebug` pass; a sound synthesis test checks the cart sound is short and quieter than a footstep. Actual device audio levels, mixing with Thai speech, gestures and lifecycle have not been tested. No APK was created or installed for this change.
- Claude review prompt: `Review the railway sound changes in /Users/nuttnunan/Documents/Child/godline-kaiju-update, including effect timing and muting, lifecycle cancellation, TTS overlap, AudioTrack volume and shared audio regressions. Verify route randomization and persistence. Do not modify files.`

## Seven railway layouts — 2026-12-06

- Expanded the existing four fixed rail layouts to seven. A new journey selects one randomly; the chosen layout is stored for resume and may repeat in consecutive journeys. Existing saved layouts remain valid.
- `testDebugUnitTest` and `lintDebug` passed. Tests check all seven layouts are distinct, selectable, and remain within the board. The new layouts have not been visually tested on a device. No new APK was built.
- Claude review prompt: `Review the seven railway layouts and their selection in /Users/nuttnunan/Documents/Child/godline-kaiju-update. Check route distinctness, board bounds, checkpoint compatibility, and tests. Do not modify files.`

## Railway spacing and save compatibility — 2026-12-06

- Reworked layout 1 to separate non-adjacent sections, redrew layout 4 after visually comparing diagrams of 2 and 4, and lowered the route area so 100 px sprites clear the top controls. Previous route indices remain valid, although layouts 1 and 4 are now different shapes.
- JVM tests check the centerlines of layout 1 stay at least 70 design px apart for points at least 300 px along the route (40 px visible gap after accounting for the 30 px sleepers), ensure all seven routes clear the controls, and decode sample existing JSON checkpoints for layouts 1–4. `testDebugUnitTest` and `lintDebug` pass. A real Android SharedPreferences round trip and game-screen or physical tablet layout have not been tested. No APK was created.
- Claude review prompt: `Review the railway clearance and save compatibility changes in /Users/nuttnunan/Documents/Child/godline-kaiju-update. Check the route-spacing test assumptions, sprite bounds, and the RailCheckpoint codec and old-save test. Do not modify files.`

## Railway preview build — 2026-12-06

- After user authorization, `assembleDebug` succeeded and the resulting debug preview was copied to `GodLine-Rail-preview.apk`. Package ID: `com.example.momyishere.kaijupreview`; this is a separate preview app and uses its own local data. Installation, touch interaction, audio and appearance on a real device remain untested.
- The railway commit contains the railway components and their compile dependencies; existing navigation and unrelated work remain uncommitted. The APK was built from the complete current workspace and therefore includes uncommitted changes.

## Word chapters of 10 — 2026-12-06 (Claude)

- Word chapter is 10 words (a theme with fewer gives all of its words); up to 3 are previously written words for revision. Word screen shows the Thai meaning, reads the word at the start and has a replay button. Visual design left for the design pass.
- Mystery fruit rule unchanged (needs every word clean); it is a random reward, which the Child project rules disallow. Pending user decision.
- Chapter position is not saved if the app is closed.
- Backup of the previous files: `../_backup_words10_20261206`.

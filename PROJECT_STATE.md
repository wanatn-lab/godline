# Project state — English kaiju update

## Full 3D order handoff — 2026-12-14

- Inspected the supplied revised `GodLine_3D_Full_Order.zip`: its 20 original entries passed ZIP validation. Confirmed the full order clarifies unique node names, adds a Bird manifest example, records the renderer limitation and adds parallel-production rework terms. These are proposal documents, not evidence of a validated 3D runtime or device performance.
- Created `design/GodLine_3D_Full_Order_with_Readme.zip` by copying the supplied archive and adding `README_FIRST_FULL_ORDER.md`, identifying the full order as authoritative over the older pilot brief. Verified hashes of all 20 original entries match and the new archive passes ZIP validation. No external sending was performed.

## 3D battle design pilot — 2026-12-13

- User selected real 3D. Added `design/GODLINE_3D_PILOT_BRIEF.md` and generated four-view 2D reference sheets for Main and Crystal. The pilot proposes two rigged models, one arena, five clips per model and one 3D attack each; these are not yet produced models or animation assets. References need artist review for cross-view consistency.
- Reviewed the 11 existing 2D attack implementations and proposed a mapping to design slots, including the mixed Stone and Abyss effects. `BattleGame.kt` currently retains an attack variant but calls the existing 2D `drawAttack` without it; no renderer or gameplay code was changed in this design pass. Updated the previous design document to reflect the real-3D direction and proposed slot names.
- Verified `design/main-five-attacks-concept.png` is present in this worktree. The minimum target tablet, app-size ceiling, model producer, renderer, 3D event format, rights and real-device performance remain open. No build or tablet test was performed in this design pass.
- Claude review prompt: `Review design/GODLINE_3D_PILOT_BRIEF.md and GODLINE_BATTLE_DESIGN.md against the current battle and attack code. Verify the proposed legacy attack mapping, 2D-versus-3D status, pilot clip names, counts, fallback and unresolved device/renderer decisions. Do not modify files.`

## English kaiju battle design — 2026-12-13

- Created `design/GODLINE_BATTLE_DESIGN.md`, an 11-character / 55-attack design handoff with screen layout, 12-battle letter sequence, per-attack rotation, reactions, sound, preservation of old modes, pause/resume, and proposed verification. Added the approved battle-screen concept and one five-attack concept sheet for Main under `design/`.
- These are design references only; they are not separate animation assets or 3D models. No battle implementation, gameplay test, APK build, commit, push or deployment was performed in this design task. Existing worktree changes were left intact.
- Claude review prompt: `Review design/GODLINE_BATTLE_DESIGN.md against the approved English kaiju battle concept and existing source. Check the 52-letter/12-round math, 55-attack count, child-friendly retry and save behavior, asset assumptions, and gaps for developers. Do not modify files.`

## ABC, cave and sound follow-up — 2026-12-07

- User reported ABC appeared replaced by numbers and effects could not be heard. Code review found the ABC route and A–Z/a–z stroke data still present; the home buttons are now explicitly labelled for ABC and numbers. The existing unit tests check the letter sequence and trace paths; the reported screen has not been reproduced, so the cause is not confirmed.
- Replaced the temporary cave shape with an image-generated transparent mine entrance. The cart shrinks and fades into the entrance as it reaches the end of the track, then the scene fades. Alignment and motion have not been validated on the game screen or tablet.
- Changed effect playback to avoid stopping a track that is already stopped and to log initialization, rewind or playback failures. Increased rail-effect playback volume and added a confirmation sound when effects are enabled. The effects are synthesized locally, not imported sound recordings; Thai speech still depends on installed device TTS and enabled voice settings. Actual audibility is not yet verified.
- `testDebugUnitTest`, `lintDebug`, and `assembleDebug` passed. Installed the debug build on the isolated emulator, but could not access its game screen for a visual or audio interaction test. `GodLine-ABC-Rail-fix-preview.apk` is a debug preview built from the current workspace; no real-device test or deployment performed.
- Claude review prompt: `Review ABC navigation, AudioTrack playback handling and the cave/cart approach in /Users/nuttnunan/Documents/Child/godline-kaiju-update. Look for regressions, visual alignment problems and reasons sounds may be silent. Do not modify files.`

## Cave exit and victory transition — 2026-12-06

- A successful trace plays the existing victory chime, moves the cart to a foreground cave at the end of the track, and hides the cart behind the cave. After the escape and Thai speech, the canvas fades out and the next stage fades in. The timer waits for the fade-in. Sound follows the effects setting; progress is saved before the animation.
- `testDebugUnitTest`, `lintDebug`, and `assembleDebug` passed. `GodLine-Rail-Cave-preview.apk` is a debug preview. The cave, occlusion, transitions, speech and sounds have not been visually or audibly tested on a device; the APK includes other uncommitted workspace changes.
- Claude review prompt: `Review the railway victory, cave occlusion and fade transitions in /Users/nuttnunan/Documents/Child/godline-kaiju-update, especially timing, lifecycle, TTS, save and sound interactions. Do not modify files.`

## Ordered number and sound update — 2026-12-06

- New railway journeys use 1–10 or 11–20 in ascending order. Existing in-progress checkpoints preserve their original order so progress and the current trace are not lost.
- Removed automatic speech before tracing and the pre-trace read button. On completion, Thai TTS queues the number twice with a pause; the transition waits for speech up to 12 seconds, and also works if voice is muted or unavailable. Backgrounding stops audio; resuming may repeat the two readings.
- Cart sounds play during tracing and escape; footsteps, quiet timer ticks and monster power sounds play during the chase. Effects follow the existing separate mute setting; fire, water and crystal monsters retain distinct power sounds.
- `testDebugUnitTest`, `lintDebug`, and `assembleDebug` passed. `GodLine-Rail-Ordered-preview.apk` is a debug preview. Actual device sound audibility, Thai voice timing, touch, animation and persistence were not tested. An in-progress journey created by an older version will retain its earlier shuffled order until completed.
- Claude review prompt: `Review railway changes in /Users/nuttnunan/Documents/Child/godline-kaiju-update, especially sequential number order and old-save compatibility, TTS queue and lifecycle, sound timing, and transitions. Do not modify files.`

## Ten-number railway rounds — 2026-12-06

- New journeys offer 1–10 or 11–20, shuffled without duplicates. After each successful trace the cart moves ahead for 2.5 seconds, then the next number uses a newly selected track and kaiju (different from the previous ones); the scene is also randomized. The existing timer and gentle retry remain. Kaiju bob and periodically use their existing power effects and sounds during the chase.
- Checkpoints for prior 20-number journeys remain readable and continue as a legacy journey. New ten-number journeys are saved locally before the escape animation, so leaving during the animation resumes at the next number.
- `testDebugUnitTest`, `lintDebug`, and `assembleDebug` passed. `GodLine-Rail-10-preview.apk` is a debug preview; no gameplay, animation, touch, audio, persistence on an Android device, or physical tablet test was performed. APK is built from current workspace including other uncommitted changes.
- Claude review prompt: `Review railway changes in /Users/nuttnunan/Documents/Child/godline-kaiju-update: ten-number sequences, legacy checkpoint compatibility, per-number randomization, escape and attack animation lifecycle, audio timing, and saved-progress races. Do not modify files.`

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

## Battle mode (A-Z) first pass — 2026-12-13
- Added a separate "ประลองไคจู A–Z" mode (home button, route `battle`): 6 battles per case (A–E … Z), 12 total, 52 letters. Final battle: computer starts with 1 of 5 segments. Pure rules in `domain/battle/Battle.kt`; saved separately in `data/BattleStore.kt` (SharedPreferences `battle_mode`); screen in `ui/screens/BattleGame.kt`. Existing ABC/Thai/number/rail progress and save keys untouched. Parent "clear progress" also clears battle data.
- Rules (user-confirmed): finishing a letter = player attack, computer loses 1; leaving the line and returning within 1.2 s costs nothing; staying off the line 1.2 s in a row = failed attempt: computer attacks, player loses 1, the same letter restarts. Lifting a finger is never a mistake. Zero player health: gentle defeat, "ลองใหม่" refills player health and keeps the same letter and the computer's lost health. Won: choose rest or next battle; nothing starts by itself.
- Kaiju: two different random kaiju per battle, avoids repeating either side of the previous pair. Each kaiju has a five-slot attack deck (all five used before reshuffle), shared by both sides.
- Attack visuals: only the 11 existing effects (one per kaiju); the five slots are recorded but all draw that one effect. 44 attacks, hit/win/lose art per kaiju and 2 new attack sounds are still to make. New sounds Hit, Win, Lose are simple synthesized tones.
- Art is 2.5D from existing images (volcano background `rail_volcano`); no 3D models exist in the project.
- Verified: `Battle.kt` compiled with Kotlin 2.0.21 and its 11 tests (`BattleTest.kt`) passed on a plain JVM with a stand-in for JUnit. NOT verified: Android/Compose code (`BattleGame.kt`, `BattleStore.kt`, `Nav.kt`, `Synth.kt` edits) was never compiled; no Gradle test, lint, build, emulator or device run; poses/lean directions, layout, sound and speech not seen or heard.
- Decisions still open: whether battle letters should also count in ABC progress (currently they do not); a gentler start for very young children (e.g. help after repeated losses).

## 3D pilot models (placeholder) — 2026-12-13
- design/pilot3d/: kaiju_main_pilot.glb, kaiju_crystal_pilot.glb (~2.3k triangles, ~130 KB each, 23 joints, flat colours, no textures), make_kaiju.py, preview.py, preview PNGs.
- Clips: Idle, Hit, Victory, Defeat + Attack_01 (Main) / Attack_02 (Crystal); event times in animation extras (no VFX/sound yet).
- Checked: Khronos glTF validator 0 errors; poses rendered by software preview (feet stay on ground). NOT tested in the Android app or on Galaxy Tab S6; no 3D renderer exists in the app yet.
- Purpose: pipeline + performance test only; not final art (blocky, differs from reference images).

## 3D partial production experiment — 2026-12-15

- Added two procedurally detailed pilot GLBs, one primitive volcano arena with spawn nodes and camera, two simple animated attack GLBs, two synthesized WAV files, preview images and generators under `design/pilot3d/`. Original artwork and existing pilots remain unchanged. These are technical prototypes, visually far from the approved characters; not full-quality production models.
- Each character has five existing clips, not nine. The arena lighting, VFX direction and impact timing require integration work. The app has no 3D renderer; none of these assets are integrated, and no APK was built.
- Khronos glTF Validator: zero errors and warnings on the two detailed characters, arena and two effects; empty reference nodes cause informational notices. WAV headers and non-zero samples were checked, but playback, visual fidelity, animation, timing, tablet performance and actual device use remain untested.
- Claude review prompt: `Review the new files under design/pilot3d/produced_preview and the generators make_detail_kaiju.py, make_pilot_scene_vfx.py and make_pilot_audio.py. Verify glTF node names, animation and VFX direction/timing, audio compatibility, and clearly identify gaps against design/GODLINE_3D_FULL_PRODUCTION_ORDER.md. Do not modify files.`

## Direction change — 2.5D first (2026-12-15)
- Owner chose 2.5D (existing 2D art + layered arena + pose images + coded VFX) while a real 3D artist is sought. The "3D design team" could not deliver production 3D; design/pilot3d stays as structure reference only.
- Order sent: design/GODLINE_25D_DESIGN_ORDER.md (6 poses x 11 kaiju + flap/hand extras, points.json, 3-layer arena). DEV work (pose switching, 44 new effects, import) starts after P1 images arrive.
- Still pending: Android compile/test of battle mode on the owner's machine; no Tab S6 measurement yet.

## 2.5D art work in progress — 2026-12-15

- Read the supplied 2.5D order; verified the 11 reference images in the archive match the project originals. Created a separate `design/25d_work_in_progress` draft: existing Main and Crystal idle references, five AI-generated pose drafts per character, and three AI-generated volcano arena layers. No game code or existing assets were changed.
- Drafts are not production-ready: Main frames have different canvas sizes and a clipped top; some poses alter proportions; alpha edge cleanup, aligned foot baselines, identity consistency and compositing need inspection. The arena PNGs are 1586×992 (not exactly 16:10). `points.json`, nine other characters, hand/wing poses and approved final assets are missing. No device or app tests were performed.
- Claude review prompt: `Review design/25d_work_in_progress against the 2.5D order in the supplied GodLine_25D_Design_Order.zip. Inspect transparency, character fidelity, shared canvas and foot baseline, arena compositing, and identify remaining assets and verified landmark needs. Do not modify files.`

## 2.5D pilot — Main + Crystal (2026-12-15)
- Code: `domain/battle/PoseLogic.kt` (pose by time/side/result; JVM test 3/3 passed via kotlinc), `ui/art/PoseArt.kt` (pose sprites, points, 3-layer arena), `BattleGame.kt` edited (drawFighter/mouthOf/chestOf/arena).
- Art: `res/drawable-nodpi/battle_{main,crystal}_{idle,windup,release,hit,victory,defeat}.webp`, `battle_arena_{back,mid,ground}.webp` (~1.1 MB total). Source = design draft P1, feet/scale normalised by DEV (scale factors tuned by eye from overlays).
- Mouth/chest points are eyeballed (PoseArt.kt). Other 9 kaiju still use the old single sprite and the old effect origin.
- NOT compiled on Android, NOT run on device. Next: user runs testDebugUnitTest + assembleDebug, then Tab S6.
- Known: draft art licence (OpenAI image tool) unchecked; P2 art from design may need re-normalising.
- (2026-12-16) `ui/art/BattleAttacks.kt`: 5 attacks each for Main and Crystal (order per GODLINE_BATTLE_DESIGN.md); other kaiju fall back to `drawAttack`. BattleGame calls `drawBattleAttack(kind, variant, ...)`. Not compiled, not seen on device. Remaining: 9 other kaiju x 5 attacks (after P2 art), new Tidal/Crystal sounds.
- (2026-12-16) `BattleAttacks.kt` now also has 5 attacks for each of the other 9 kaiju (shared pieces: proj/beam/rings/groundWave/spikes/pillar/spiral/zigzag). Still uncompiled and unseen on device; these 9 use the old single sprite, no pose art.

## Web port foundation — current work
- Owner requested a QR-accessible browser game with the ABC, Thai, number railway and kaiju battle modes; exclude vocabulary. Existing application is Android/Compose, so it cannot be hosted as a browser game unchanged.
- Added `web/glyphs.json`, exporting the existing Android tracing geometry and speech labels (52 English letters, 44 Thai letters, 20 numbers) from the local compiled classes; those classes postdate the Kotlin files, but exact build provenance is not verified. Regenerate after a fresh successful Android compilation before release. Added `web/tracing.mjs`, a port of the polyline and stroke rules, plus `web/tracing.test.mjs`.
- `node --test web/tracing.test.mjs` passes 5 tests, covering dataset counts, resume, off-path handling, long-line shortcut rejection and following all exported strokes. These are code-level tests only; no browser, touch, UI, speech, animation, saving, hosting or tablet tests have been done. No website was deployed and no QR code exists yet.
- Remaining: implement and verify all four actual game modes, asset loading, UI, persistence and audio, then stage and validate publicly accessible hosting. Do not present the tracing foundation as a playable game.
- Claude review prompt: `Review the web tracing foundation in web/tracing.mjs and web/glyphs.json against domain/tracing/Tracing.kt, Letters.kt, ThaiLetters.kt, Numbers.kt. Check geometry, projection, completion and data provenance, and suggest missing tests. Do not modify files.`

## Web local progress foundation
- Owner specified that each device keeps its own progress. Added `web/progress.mjs`, with separate localStorage keys for ABC, Thai, railway and battle; errors and invalid JSON are returned to the caller. This is a storage foundation only, not yet connected to any screen. Each mode must define and validate its own snapshot before loading it.
- `node --test web/tracing.test.mjs web/progress.test.mjs` passes 9 tests including simulated independent devices, storage failures, corruption and the tracing checks. Browser persistence, real devices, reload behavior, game screens and deployment remain untested.
- Claude review prompt: `Review web/progress.mjs and web/progress.test.mjs for safe local-only persistence, error handling and gaps before the four game modes integrate it. Do not modify files.`

## Web partial playable build and Vercel preview attempt
- Added a partial static browser version under `web/`, with four tracing screens, the original exported strokes and copied local artwork, local progress per mode and per railway number range. Excludes vocabulary. This is an incomplete preview: no audio/speech, combat effect animations, railway escape animation, original Android UI/behaviour parity or full progression verification. Do not describe it as production-ready.
- `node --test web/tracing.test.mjs web/progress.test.mjs`: 9 tests passed. Desktop headless Chrome followed real strokes for A→B, ก→ข, 11→12 and battle A→B (opponent loses one segment); reload and independent number ranges passed; no page errors in that run. No real tablet or full-journey tests.
- Uploaded preview files using the Vercel connector for team Nutt; creating new project `godline-web-preview` was rejected with 403: no permission to create a project. Existing `jinko-order` was not modified. The local Vercel CLI credential was invalid, so a separate temporary CLI login was started for the user to authorize. No Vercel deployment or public URL exists at this point.
- Claude review prompt: `Review the partial browser game in web/ against the Android ABC, Thai, railway and battle modes. Check tracing, local save validation, end-of-round handling, pause/lifecycle and child safety; list feature gaps and security issues. Do not modify files.`

## GitHub Pages web preview
- After the owner chose GitHub Pages, published the incomplete static web preview from an independent `web-preview` branch of `wanatn-lab/godline`, commit `73ffa997dc7856f3d397dd5c02346b8a66c7fb52`. Pages was previously disabled; configured it to publish the root of that branch. Existing Android branches were not changed. Public preview: https://wanatn-lab.github.io/godline/ . Rollback: disable Pages in repository settings, or choose a different publishing branch after review.
- GitHub Actions `pages-build-deployment` run 51706721980 completed successfully. Opened the real public URL in Chrome, verified the four-mode menu and ABC screen with original art, traced the first stroke of A (1/3 to 2/3), and saw no browser console errors. Previous local tests covered tracing one character in each mode, persistence and range separation. A physical tablet and complete journeys have not been tested.
- This is an incomplete preview: audio and spoken letters/numbers, full combat VFX and animation, authentic railway escape and other Android features are missing; do not advertise it as the finished game. No QR created yet. `web/vercel.json` security headers are Vercel-specific and are not applied by GitHub Pages.

## Web animation update
- GitHub Pages preview branch `web-preview` (commits `c541a74`, `933f48b`). Removed ก–ฮ from the browser menu. ABC's original Main kaiju follows the writing point, breathes fire and collapses the building after a clean trace, or walks back after a mistaken trace. Existing saved progress stays on the same browser origin.
- Railway uses the seven waypoints sets from Android, smoothed into curves, with a timed chase, pursuit effects, and a 2.5-second escape that shrinks and fades the cart into the tunnel. Battle uses Android timing for the forward step, impact and recoil, and displays the health change on impact. Effects are adapted for the web and speech/audio are still missing.
- Local checks: 12 Node tests, bounds and endpoints for all seven routes, and desktop Chrome traces in all three modes checking canvas movement, progression, and railway save/reload without page or asset errors. Physical tablet and real touch testing are pending.
- Claude review prompt: `Review the God Line web motion update in web/app.mjs, web/rail.mjs, and web/motion.mjs. Compare railway and battle timing, transitions, and sprite placement with the Android sources. Do not edit files.`
- GitHub Pages run 51745533916 succeeded. Repeated the same Chrome smoke checks at the live versioned URL and observed motion and progression in all three modes, plus railway reload and no page or asset errors. Rollback is a revert on `web-preview` followed by its normal Pages deployment. QR is pending owner testing.

## Web UI and original ABC scene
- Updated the God Line Pages preview in `web-preview` commit `38a264d`. The ABC scene follows the Android `drawGarden` and `drawBuilding` artwork, with blue sky, green hills and a blue-grey tower that sinks into rubble. Kept the established motion timing and adapted the fire target to the tower's new placement.
- Reworked the three mode cards, writing panel, and battle health bars. On narrow portrait screens, the writing panel is above the scene at a larger usable scale, with portrait coordinates mapped to the original trace paths.
- Local verification: 12 Node tests passed. Desktop Chrome completed sample letters/numbers in each mode and checked animation, health and railway reload. A 390 px emulated touch screen traced A to B without horizontal overflow. Physical devices and performance comparison with the APK remain untested.
- Claude review prompt: `Review the God Line web UI refresh in web/abc-art.mjs, web/app.mjs, web/index.html and web/style.css. Check the Android garden/tower visual reference, portrait coordinate mapping, and retention of game motion. Do not edit files.`
- Pages deployment 51746975634 succeeded. Repeated all three mode checks and portrait touch emulation at the live URL, with no browser or asset errors. Roll back by reverting `38a264d` on `web-preview` and letting Pages rebuild.

## Responsive web play area
- GitHub Pages preview commit `c1b8fd9` fits the game board and controls to the available viewport. Portrait stacks separate writing and scene canvases. Landscape keeps both in one stage. The drawing surface retains its aspect ratio and maps pointer coordinates from the visible art even when it has side margins.
- A touch in the scene cannot start a stroke. Canceling a pointer or changing orientation preserves the current valid stroke position in local storage. The approved artwork and game timelines remain as in the previous release.
- Local checks: 12 Node tests passed. Chrome verified sample play in all three modes and railway save/reload. Six portrait and four landscape sizes from 320×568 to 1280×720 fit without scrolling. Emulated touch resumed a partially drawn stroke after rotating and finished A. Physical mobile devices remain untested.
- Claude review prompt: `Review the responsive update in web/index.html, web/style.css and web/app.mjs. Verify viewport sizing, contain-fit pointer mapping, touch cancellation, and rotation with saved progress. Do not edit files.`

## Background music for web modes
- Added owner-supplied WAV tracks to GitHub Pages preview, commit `9c2de26`: Giggles & Stomp for ABC, Sunny Tram Trot for railway, Monster Chalk Challenge for battle. Audio loops at browser volume 0.12 with a persistent mute button. Playback pauses in background and on round-end overlays, and stops when leaving the game. Files remain WAV (about 11 MB each); device listening and perceived volume have not been checked.
- 15 Node tests pass, including mode selection, mute persistence and playback blocking. Chrome mobile emulation checked the button, saved preference and screen width. GitHub Pages run 51798301338 succeeded, and live URLs for all three WAV files return HTTP 200. Real device audio and autoplay behavior remain untested.
- Claude review prompt: `Review web/music.mjs and its integration into web/app.mjs for browser autoplay, lifecycle, volume, pause and preference behavior. Do not modify files.`

## เว็บทดลอง — ต่อท่อและเสียงเอฟเฟกต์
- เพิ่มเกมต่อท่อบนเว็บจากกติกาและข้อมูล 30 ด่านเดิมใน `app/src/main` เลือกท่อ วาง คืน และหมุนได้ตามด่าน ตรวจเส้นทางจากก๊อกถึงต้นไม้; บันทึกด่านถัดไปในเบราว์เซอร์เครื่องนั้น (ชิ้นท่อระหว่างด่านยังไม่บันทึก)
- เอาประลองไคจูออกจากเมนูเว็บ โดยเก็บโค้ดและข้อมูลเดิมไว้; เกมเขียน ABC และรถรางยังอยู่
- นำเสียงที่ผู้ใช้ส่ง 20 ไฟล์มาใช้กับเหตุการณ์ที่เกี่ยวข้อง มีปุ่มเอฟเฟกต์แยกจากเพลงและจำค่าในเครื่อง เสียงประลองเก็บไว้แม้ซ่อนเกมแล้ว
- ทดสอบ Node 20 รายการผ่าน รวมตรวจเฉลยครบ 30 ด่าน; Chrome จำลองมือถือทดสอบต่อท่อด่านแรก โหลดด่านต่อไปและปุ่มเสียงผ่าน ยังไม่ได้ฟังเทียบระดับเสียงหรือทดสอบบนมือถือ/แท็บเล็ตจริง
- เว็บทดลอง: Git branch `web-preview` commit `047665a827545c7379f804995bc1880f364512ff`; เผยแพร่ GitHub Pages แล้ว; Chrome ทดสอบผ่าน URL จริงสำหรับด่านแรก การจำด่าน และปุ่มเสียง

## WaterP2 APK alignment
- Imported 77 original levels from user-provided WaterP2 (1).apk; both plant outputs must connect where present.
- Updated pipe proportions and colors using existing native drawing source, wet pipe display and flowers on completion.
- Node 20 tests passed, including all 77 provided solutions; Chrome mobile simulation first-level workflow passed. APK visual parity and actual-device behavior remain unverified.

## Pipe latest-source correction
- Located actual latest source at `/Users/nuttnunan/Desktop/GPT Jinko Codex/WaterPipeGame`; source levels equal user APK JSON (77 levels), including plantRow3 which previous web implementation omitted.
- Ported original asset files, native board geometry (1280×800), image offsets, wood tray, water tower and tiered flower beds. Replaced placeholder SVG/emoji game art.
- Added drag placement/moving/return, tap rotation where allowed, all-flower completion with sequential water and bloom, level selection, and local draft persistence.
- Node 21 tests pass including all original solutions and third-outlet rejection. Chrome local real drag/win/reload and portrait-width checks pass. Actual tablet and pixel-identical APK comparison not performed.
- Review handoff: `web/PIPE_SOURCE_REVIEW.md`. Preview deployment uses existing web-preview branch; rollback previous commit 4d024ac.
- Preview commit 8d9caaa18919efeb5ea70a1e872cd69fb5c283f5 deployed successfully (GitHub Pages run 51867547658). Live Chrome drag/win, 77-level selector, saved reload and portrait overflow checks passed after deployment completed. Prior live attempt timed out while deployment was propagating; repeated once after success and passed.

## Online named completion times
- User explicitly requested cross-device online nickname/time rankings, and selected `wanatn-lab's Org` for a separate God Line Supabase project.
- Created separate project `njadhutlroebypgvwpyu`, production and preview tables/functions. Existing unrelated Supabase projects untouched (the old generic project timed out twice during read-only discovery).
- Implemented server start/finish clock and nickname submission after completion; tables sorted by elapsed time, separated for ABC 52 letters, each railway set and each pipe level. Client stores run capability locally for resume; no server credentials in browser/source.
- Public rankings show only submitted nickname and elapsed time, up to 50 results per board. Existing local game progress preserved. Timing includes time away and animations. Pre-feature partial progress is not eligible as a complete timed set.
- Node tests 24/24 pass. Preview API verifies start/finish/submit, duplicate finish stability, order, invalid boards/names and wrong-token rejection. Local Chrome verifies real pipe completion, server timing, nickname rejection/retry/save, another browser reading same results, no page errors and portrait width.
- Supabase security issues: complete check, zero warning/critical issues. RLS true and direct anon select/insert false for both tables. Production submitted row count remains zero; test submissions are isolated to preview table.
- Real staging Pages commit `bbd4ce9846c85e486a1c06d75960a06ef6e6b31b`, deployment verification in progress. Backend design/review/disable procedure: `web/backend/README.md`.
- Real staging URL `https://wanatn-lab.github.io/godline/pipe-ranking-preview.html` passed the same Chrome end-to-end workflow, including a second browser reading saved preview results. First attempt happened before Pages was ready and timed out; rerun after successful deployment passed.
- Enabled production in Pages commit `66231377ac79c657717c4a1dcad7e5016ff93e05`; GitHub Pages run `51920276746` completed successfully. Production Chrome smoke passed main menu, real server-start call, 80 board choices, empty real-player results, portrait width and no JavaScript errors. No QA nickname was submitted to production.
- URLs: https://wanatn-lab.github.io/godline/ and https://wanatn-lab.github.io/godline/rankings.html . QR destination remains unchanged. To roll back the web feature, revert commit 6623137 on web-preview; retain backend tables and submitted records. No environment secrets were added to web files or Git. Actual mobile/tablet hardware and full ABC/rail completion through the UI were not tested in this change; shared timing unit tests and pipe end-to-end tests cover the new integration path.

## UI responsiveness and performance fix
- Reproduced fixed landscape pipe canvas spilling below viewport and a tiny portrait game area. Idle pipe game performed ~1,500 image draws/second and startup transferred ~16 MB under the local audit.
- Added separate portrait geometry, fitted landscape canvas, toolbar outside scene, 44px-high controls, multi-row tray, letterbox-aware pointer projection and single-primary-pointer drag handling. Preserved original levels and gameplay rules.
- Pipe now draws on interaction/resize or during water animation, with zero idle draws and no hidden-tab drawing. Writing games prioritize 60fps input and limit idle animation rendering to 30fps; paused scenes stop repeated drawing.
- Added optimized WebP and AAC music copies, kept original PNG/WAV. Pipe measured startup ~0.87 MB (~95% less transfer); same 4× CPU-throttled audit showed zero idle image draws and no viewport overflow on 390×844, 844×390 and 1280×800. Music ~11 MB→~0.72 MB per track. No hardware performance guarantee.
- Node tests 26/26 passed. Verified original A→B and 1→2 input/animations, actual pipe drag→win, invalid nickname/retry/save and cross-browser preview results. Checked three-flower level 77 in both orientations. Original online backend and timing rules unchanged.
- Staging Pages commit f9855f317eef08223f605e50361743dd7f0cfaec / run 51921640214 succeeded; real staging URLs passed both responsive pipe/online and ABC/rail writing workflows.
- Detailed measurements and focused Claude review prompt: web/UI_PERFORMANCE_REVIEW.md. Physical device and ear-level audio testing not done. Unrelated Android working tree changes were not edited in this task.
- Production Pages commit `80a450322aa4f9a0e879319df392413bfd653a45`, run `51921923267` completed successfully. Real production Chrome smoke passed 390×844, 844×390 and 1280×800: full document fits viewport, toolbar controls visible and ≥44px, idle pipe draw count unchanged, AAC music HTTP 200/206, writing page and online results load, no JavaScript errors. No QA nickname submitted to production.
- Rollback: revert 80a4503 on web-preview; original PNG/WAV and online records remain available. Preview checkout is clean. Versioned CSS/script references updated to avoid stale game code; public QR destination unchanged.

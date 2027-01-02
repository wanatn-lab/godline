# Responsive UI and rendering verification

Actual defects reproduced locally using the deployed source:
- Pipe canvas fixed at 1280×800 without viewport-height fitting: 844×390 landscape produced a 567px document, hiding the lower tray until scrolling.
- Pipe portrait reduced the entire landscape scene to 244px high on a 390×844 screen.
- Pipe idle continuously performed about 1,500 drawImage calls/second.
- Pipe startup transferred about 16,013,200 bytes. Source PNGs were much larger than their displayed size; 60-second music used ~11 MB PCM WAV per track.

Change:
- Native portrait board/tray geometry with multi-row slots; full-scene landscape fit inside dynamic viewport. Toolbar moved out of game-art overlay; controls stay at least 44px high. Pointer projection compensates for fitted-canvas margins.
- Pipe draws only after interaction/resize and while water animation runs. No hidden-tab drawing. Writing games keep 60fps input rendering while using a 30fps ceiling when no pointer is active, and stop repeated paused-frame drawing.
- Add optimized WebP copies and AAC M4A music (~0.72 MB each). Preserve original PNG/WAV. Same art, level data, gameplay rules, volume setting and timing API.

Same local Chrome audit with 4× CPU throttling (simulation, not actual tablet):
| Pipe screen | Startup bytes before | After | Idle image draws/s before | After | Document height before/after |
| --- | ---: | ---: | ---: | ---: | --- |
| 390×844 | 16,013,200 | 865,522 | 1,500 | 0 | 844 / 844 |
| 844×390 | 16,012,900 | 865,222 | 1,500 | 0 | 567 / 390 |
| 1280×800 | 16,012,900 | 865,222 | 1,500 | 0 | 839 / 800 |

Pipe startup still showed one 158–168ms long task under 4× CPU throttling (previously 286–293ms). These are individual audit runs, not a device performance guarantee. Different scene selections prevent treating railway byte totals as an exact paired comparison.

Validation so far:
- Node: 26 tests, all passed, including all 77 original solutions and geometry bounds in both orientations.
- Chrome: drag a real piece, complete level, submit nickname to isolated preview backend and read in another browser passed.
- Three-flower last-level screenshots in portrait/landscape inspected; no viewport scrolling needed.
- Actual strokes A→B and 1→2 through original success animations passed on portrait screen.
- No tested page JavaScript errors. Original level JSON and online results backend unchanged.
- Actual tablet, physical audio playback and real poor-network performance are not yet tested.

Claude review prompt:
Review the scoped responsive/performance changes in pipe.mjs, pipe-view.mjs, pipe.css, app.mjs, music.mjs, style.css and index/pipe HTML. Compare with the previous deployment 6623137. Look for missed invalidation, stale water/drag state, orientation projection errors, cropped controls or three-flower outlets, AAC/WebP compatibility and accidental gameplay/timing changes. Run node --test web/*.test.mjs and inspect both orientations. Use only the preview leaderboard endpoint for test submissions; do not edit files during review.

Deployment verified:
- Staging commit f9855f3 / Pages run 51921640214 succeeded; real staging pipe+online and ABC/rail input tests passed.
- Production commit 80a4503 / Pages run 51921923267 succeeded. Real production verified viewport bounds and visible ≥44px toolbar controls at 390×844, 844×390 and 1280×800, zero idle pipe redraw, compressed music response, writing and ranking page load with no JS errors. No production QA name submitted.

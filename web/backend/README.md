# God Line online timing

Uses a separate Supabase project `njadhutlroebypgvwpyu`. Server-only credentials are read from automatic Edge Function environment variables, never shipped to browsers.

- Production: `godline_runs`, Edge Function `godline-leaderboard`.
- Staging: `godline_runs_preview`, Edge Function `godline-leaderboard-preview`. QA names belong only here.
- RLS enabled; anon/authenticated have no direct table permissions. Public responses contain submitted nicknames and elapsed milliseconds only. Mutating an existing run requires its unguessable capability token, hashed at rest.
- Timer starts when a set/level opens and freezes after completion, before typing a nickname. It includes animations, pauses and time away from the page. Maximum 24 hours. Saved partial progress from before online timing remains playable but cannot be submitted as a complete timed set.
- Boards: ABC all 52 letters; railway 1–10 and 11–20 separately; pipe levels 1–77 individually. Lowest elapsed time first; submission order breaks equal-time ties. Top 50 per board.
- This is a casual leaderboard. The server computes elapsed time but does not independently simulate every gameplay action. Per-instance throttling is best effort, not a global abuse prevention service.
- Completed runs are public only after nickname submission. Keep real full names out of the leaderboard.
- `leaderboard.sql` creates production schema. Staging substitutes table name and index name. `leaderboard.ts` uses REST without SDK dependencies. Staging substitutes its table name.
- To disable: empty `leaderboardEndpoint` in `leaderboard-config.mjs` and deploy the web files; gameplay and local progress continue. Preserve existing online records.
- No production records were fabricated during verification. Actual tablet testing remains outstanding.

Review prompt for Claude:
Review leaderboard.mjs, leaderboard-config.mjs, backend/leaderboard.ts and backend/leaderboard.sql, plus the integration in app.mjs and pipe.mjs. Check server timing, finish-before-name behavior, idempotency, all board boundaries, existing saved progress, failure recovery, XSS, capability-token handling and RLS. Run node --test web/*.test.mjs. Report reproducible defects without modifying files. Use only the preview endpoint for test submissions.

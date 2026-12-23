# Progress — Telenor Quiz Auto v2.0

Any new session: read this file first. Work branch: `arena/bd298859-telenor-quiz-auto`.
Big files (screenshots, test APKs, reports) are in Google Drive, folder **Telenor Quiz Auto**.
Never commit screenshots of My Telenor here. They show a phone number and this repo is public.

## Status: PLAN SENT, WAITING FOR "Approved". No app code changed yet.

## Done
- Read all code, the workflow, the scripts, the Private-DNS-Toggle repo (design, widget, updater) and DailyMB (read only).
- Looked at 11 My Telenor screenshots (large phone 1080x2200, small phone with 3-button navigation).
- Saved 6 screenshots to the Drive folder. Upload limit hit: still to upload `small-2` (home with ad), `small-3` (Free MBs), `small-4` (Play & Win).
- Wrote `ci/inapp_update_test.py`: taps the app's real "Check for update" button on an emulator. NOT RUN YET.
- Wrote `ci/app-ci.yml.txt`: the one workflow file the owner must add on `main` as `.github/workflows/app-ci.yml`.

## Blockers (owner must do)
1. **Signing key.** GitHub has no signing secrets. Run 51310161390 failed with "Missing signing secrets".
   v1.2, v1.3 and v1.4 were built elsewhere with a local `build-manual.keystore` (alias `tqa`) and uploaded by hand.
   Required certificate SHA-256: `3A:9C:38:67:AC:3B:BD:6A:57:58:6B:26:86:F3:B2:27:27:4B:9D:22:DE:F9:4E:76:5C:9B:0F:43:92:ED:67:6B`.
   Never create a replacement key without the owner's clear yes.
2. **Workflow file.** The agent's GitHub connection has no `workflows` permission, so it cannot add or edit files in `.github/workflows/`.
3. **Missing screens:** Free MBs before claim, claim popup, Play & Win start, every quiz step, result. Also the v1.4 debug report.

## Bugs confirmed by reading v1.4 code
- Stuck in Free MBs: `backToPlay()` presses Back once and sets stage 2. If Back did nothing, stage 2 never presses Back again.
- Runs only on screen events, so a quiet screen freezes it and the 3-minute limit is not checked.
- "Tapped Home tab" has no counter, so it can repeat until the time limit.
- Free MBs is saved as claimed right after the tap, without proof.
- `isClaimButton("claim now")` is accepted anywhere on the Free MBs screen. The small phone shows an AD with "CLAIM NOW".
- START never checks that Accessibility is on. The saved `a11y` flag can also be out of date.
- Quiz answers are used in order (item 1 for question 1) with "contains" matching. The question is never read.
- Debug report says 1.3. Version is typed in four places.
- Workflow is started by `version.json`, so phones see the new version before the APK exists. Tests run with `|| true`.
- Update download does not check signer or HTTP status.

## Likely, needs the debug report to prove
- On Home, the Free MBs label sits behind the bottom bar at first. A position tap there hits the bottom bar, not the tile.
- The top-left arrow may be hidden from the service (`flagIncludeNotImportantViews` is not set).

## Facts for later
- v1.2, v1.3 and v1.4 (versionCode 3, 4, 5) all read `version.json` on `main`. v1.2 also reads DailyMB `telenor-answers.json` as an answers fallback.
- `uiautomator dump` waits for a still screen, and Free MBs has a live countdown. Direct mode should read the screen another way.
- The agent's sandbox cannot download Actions logs, artifacts or release files. CI must report through annotations.

## Next (after "Approved")
See the plan in chat: CI and update safety first, then the engine, then the design and widget, then Direct mode, then release.

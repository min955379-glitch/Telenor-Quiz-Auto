# PROGRESS — Telenor Quiz Auto

## Current status (2026-12-24)
- Latest **v2.10 (versionCode 16)** full bug-fix release; Gradle build added;
  same package/key/URLs/JSON fields; 200+ unit tests pass. Real-phone test
  pending — not claimed proven on device. version.json intentionally left
  at 15/2.9 until a real signed v2.10 APK is built and released (rules:
  update version.json last, only after release verify).
- Latest **v2.9 (versionCode 15)** Gemini 24-bug fix; tests 209 passed;
  local signed APK SHA-256 `ea6c01a40d2be2cdeec7adf1b315f90cfe5c4f172e3230aca919231fad9c6ccf`, 54,364 bytes, same cert
  3a9c3867...92ed676b. `version.json` updated only after Release v2.9
  APK re-download SHA+signature verify. Real-phone test pending.
- What the app is, the exact goal, why, rules, done/going-on/planned:
  `README.md`, `PLAN.md`, `ROADMAP.md` in this repo. Read them before
  changing anything.
- Open: Ibrahim's real-phone test of v2.8 single-part buttons and the
  update tap from v2.7. Not yet confirmed — do not claim proven.
- Daily answers automation runs 05:30/06:00/07:00 PKT; `answers.json`
  dated 2026-12-24 at this update.
- 2026-12-24 docs update (Ibrahim's instruction): `README.md` rewritten to
  current v2.8 state (5 daily answers, Re-check, Free MBs / Play & Win
  buttons, auto-update banner), new `PLAN.md` (goal, why, never-break
  rules, definition of done) and `ROADMAP.md` (done / going on / planned /
  not planned), this status section added. **Docs only — no code, no
  version, no `version.json`/`answers.json` change.**

## v2.0 (versionCode 6) — RELEASED 2026-12-23
Release: https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.0 — downloaded release APK verified: SHA-256 `49fdd92418e1eb8ba32e7ed5d4b607327a5a1e409149a1cbf27c02ae3aa0dd78` matches, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` identical to v1.4, package `com.ibrahim.telenorquizauto` versionCode 6 / 2.0. Only after that, `version.json` updated to code 6 / 2.0. APK direct link (Muse storage, expires 2026-12-25T14:47:52Z): https://muse.ai/files/1394077353788625/1824150415359306/h1xmuie26jl6djaufnzcqyjx/TelenorQuizAuto.apk

### Bugs addressed
- [x] Scroll: screen checked after each scroll; identical screen = stuck count, stop/give up honestly. No tile tapped behind bottom bar (`tileSafe`: fully on screen and above bottom-nav top, else scroll to reveal and re-check).
- [x] Back verified: screen must change after Back; escalation Back → on-screen back arrow (top area) → Home tab → reopen My Telenor → honest stop.
- [x] Timed Handler loop (1.1s) re-checks static screens, not events only; per-stage timeouts (home 70s, Free/Play 50s, quiz 150s), no-progress retries max 3, overall 4-minute limit, wrong-package relaunch max 2.
- [x] Never ads CLAIM NOW: removed from claim buttons, `isForbidden` + `tap()` guard everywhere. Claimed only on proof screens (already availed/collected, tomorrow's reward, You Win/congratulations+reward, already played); button tap alone never marks claimed, no-proof finish says NOT marked.
- [x] Quiz daily 10 answers: 1–10 accepted everywhere (fetch, manual, update-answers.sh), >10 refused. Matched by `question_text` similarity (best ≥0.45, margin ≥0.10, used answers not reused); unsure/ambiguous/duplicate-option/missing-option stops, no guessing. Empty `question_text` = logged order fallback.
- [x] Accessibility really ON: `Settings.Secure` ACCESSIBILITY_ENABLED + ENABLED_ACCESSIBILITY_SERVICES parsed for our component, checked in status, before START, and again after answers load. OFF = no RUNNING, dialog + settings. Widget Start goes through same gate.
- [x] Modes Accessibility + Direct (Shizuku): install detection (`moe.shizuku.privileged.api`), permission check/request (`API_V23`), open-Shizuku + guidance dialogs. Honest limit stated in app/README: no Shizuku API library/UserService in this build, cannot inject taps; Direct START prompts before Accessibility fallback, never silent, never fake RUNNING.
- [x] Private DNS style navy/gold/cream light + dark, no green; responsive dp layout (no raw px sizes); resizable widget (Start/Stop/status, horizontal+vertical resize, 2x1 target cell).
- [x] versionCode 6 / versionName 2.0 single source `Config.java`; `build-manual.sh` parses Config, fails if keystore missing, never creates a new key (verified in temp dir: exit 1, no keystore created).
- [x] Workflow (local file only): update-metadata push trigger removed (tag `v*` + manual dispatch only), version read from Config, `./run-tests.sh` without `|| true` so test failure fails release.

### Verification (2026-12-23)
- Tests: `./run-tests.sh` → **81 passed**.
- Build: `./build-manual.sh` → Telenor Quiz Auto 2.0 (6), 41,937 bytes.
- Signing cert SHA-256: `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` (matches 3A9C…676B, same key as v1.4).
- APK SHA-256: `49fdd92418e1eb8ba32e7ed5d4b607327a5a1e409149a1cbf27c02ae3aa0dd78`
- APK manifest checked: versionCode 6 / 2.0, Shizuku permission + query, widget receiver + appwidget provider, accessibility service.

### Pending (needs Ibrahim approval / real phone)
- [ ] Real-phone test: Accessibility gate, Free MBs, 10-question quiz with `question_text` answers, widget, light/dark. Telenor UI text/bounds can differ; proof-screen phrases may need tuning from debug report.
- [ ] Daily answers job: publish 10 answers **with question_text** each morning (script alone writes empty question_text = order fallback).
- [x] Release v2.0 published; release APK re-downloaded, SHA + signature verified vs v1.4, then `version.json` updated to code 6 / 2.0.
- [ ] Shizuku tap injection would need the Shizuku API library + UserService — separate decision, not in this build.

## v2.1 (versionCode 7) — RELEASED 2026-12-23
Release: https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.1 — downloaded release APK verified: SHA-256 `3232c01753af647247b95994a14c084bbc93c8a6faf2f9d883575ab8692bd518` matches, 42,076 bytes, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` identical to v2.0, package `com.ibrahim.telenorquizauto` versionCode 7 / 2.1. Only after that, `version.json` updated to code 7 / 2.1.
- UI polish per spec; automation logic preserved. Direct/Shizuku removed, migration clears old mode pref.
- Tests 87 passed.
- Not tested: real phone UI/widget/update tap from 2.0.

## v2.2 (versionCode 8) — RELEASED 2026-12-23
Release: https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.2 — downloaded release APK verified: SHA-256 `24ec71bbc79ff95f636c8ca16abfb1d7e771894e4622aa4bf030400fa16b027c` matches local APK, 42,076 bytes, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` identical to v2.1, package `com.ibrahim.telenorquizauto` versionCode 8 / 2.2. Only after that, `version.json` updated to code 8 / 2.2.
- Widget polish only: title + one button, duplicate claimed/status text removed, responsive height/padding, resize callback refreshes widget.

## v2.3 (versionCode 9) — RELEASED 2026-12-23
Release: https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.3 — downloaded release APK verified: SHA-256 `aefa985bd95a5dbd6e8fad2550d01098d3b055f61aa1ab256f1f96cfd1c300b2` matches local APK, 46,172 bytes, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` identical to v2.2, package `com.ibrahim.telenorquizauto` versionCode 9 / 2.3. Only after that, `version.json` updated to code 9 / 2.3.
- Screenshots checked: local + Drive folder has 6 (Home top/scrolled, Free MBs after claim x2, Play & Win already played, small Home). Missing: Play & Win before playing/Test Your Skills, quiz question, quiz result/Claim, Free MBs claimable-today screen. Labels for those NOT invented.
- Bug1: Home detected at top (Remaining Usage/Balance + bottom nav, Rewards below fold); max 2 Home taps.
- Bug2: never tap "Free MBs" title/generic MBs; lowest non-availed DAY row (availed paired by node order) or real claim button.
- Bug3: Claim Now only on confirmed Free MBs screen or after own answers; blocked Home/popup/before quiz. Buy etc still forbidden.
- Bug4: Free MBs + Quiz separate proof/failure; Claimed ✓ only both; retry only missing part.
- Engine: classify Loading/Popup/Home/Free/Play/Login/Unknown, popup close, loading wait, Urdu detect, visible nodes only, proof tightened.
- Debug: version/Android/screen/font, stage/detected screen, both proofs/failures, last 100 actions, redacted screen dump text/id/clickable/selected/bounds.
- Tests: 103 passed incl fake-screen unit tests for bugs1-4. No emulator/fake My Telenor app, no real-phone test — not proof for real app.
- Build 2.3 code9, 46,172 bytes, SHA-256 aefa985bd95a5dbd6e8fad2550d01098d3b055f61aa1ab256f1f96cfd1c300b2, cert 3a9c3867…92ed676b same key.
- version.json updated to 2.3/code9 only after Release v2.3 APK re-download, SHA+cert verified.

## v2.4 (versionCode 10) — RELEASED 2026-12-24
Release: https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.4 — downloaded release APK verified: SHA-256 `81867dd6992478e9b067643fc4bd81c920c02543c988f75cefa232c2ef2d3a9a` matches local APK, 46,172 bytes, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` identical to v2.3, package `com.ibrahim.telenorquizauto` versionCode 10 / 2.4. Only after that, `version.json` updated to code 10 / 2.4.
- Free MBs: "Tap Below to Claim" banner is claimable, NOT proof. Proof needs tomorrow timer / availed. Scroll down fast (550ms checks, up to 6) to yellow CLAIM before any day-row fallback; never already-claimed without scroll/proof.
- Quiz: YOU WON + Claim Now is result, not proof — tap Claim Now; proof is "received the reward", then tap X top-right, then mobile home if both done.
- Faster: loop 450ms, answer/Next waits 650ms, claim waits 900-1200ms, still verify question/screen change, no guessing.
- Claimed only both Free+Quiz proof (unchanged).
- Widget/app start: My Telenor opened once direct (single-launch guard), work starts immediately, answers load in parallel, no repeated reopen/Back loop.
- Tests 107 passed. Build 2.4 code10, 46,172 bytes, SHA-256 81867dd6992478e9b067643fc4bd81c920c02543c988f75cefa232c2ef2d3a9a, cert 3a9c3867…92ed676b same key. version.json updated to 2.4/code10 only after Release v2.4 APK re-download, SHA+cert verified.
- Not tested: real phone.

## v2.5 (versionCode 11) — RELEASED 2026-12-24
Release: https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.5 — downloaded release APK verified: SHA-256 `081465dace09892db2da124983d3b2d606666e906190965761b1146ece447e4a` matches local APK, 46,172 bytes, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` identical to v2.4, package `com.ibrahim.telenorquizauto` versionCode 11 / 2.5. Only after that, `version.json` updated to code 11 / 2.5.
- Why v2.4 not seen: raw version.json live 2.4/code10, but app only checked manually in hidden More, no cache-buster, raw CDN lag (checked ~2 min after publish).
- Fix: auto-check update on every app open/resume (60s throttle), cache-buster + no-cache, visible "Update X is available / Install update" banner on main screen, download+SHA+install screen on tap. Manual check kept.
- STRICT RULE (Ibrahim 2026-12-24): every future change must arrive through auto-update — same package/key, higher versionCode, release APK verified first, version.json last, auto-check banner must keep working.
- Tests 110 passed. Build 2.5 code11, SHA-256 081465dace09892db2da124983d3b2d606666e906190965761b1146ece447e4a, cert 3a9c3867…92ed676b same key.
- Not tested: real phone banner/update tap.

## v2.6 (versionCode 12) — RELEASED 2026-12-24
Release: https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.6 — downloaded release APK verified: SHA-256 `88e7ead3046463f5bd4e6a2e493327e6eb024c776462c17160fefd10c3587f63` matches local APK, 50,268 bytes, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` identical to v2.5, package `com.ibrahim.telenorquizauto` versionCode 12 / 2.6. Only after that, `version.json` updated to code 12 / 2.6.
- Ibrahim: no Re-check option; app showed Claimed without claiming MBs.
- Fix: always-visible "Re-check" button under Claim MBs on main screen, even when Claimed ✓ (disabled only while running, label Re-checking…). Tap clears saved Free MBs + Quiz claimed proof (false claimed) and reruns full Free MBs + Quiz check/claim. Proof cleared only after Accessibility ON + My Telenor found checks pass. Claimed ✓ again only on real proof for both parts. Widget unchanged one-button.
- Tests 117 passed. Build 2.6 code12, 50,268 bytes, SHA-256 88e7ead3046463f5bd4e6a2e493327e6eb024c776462c17160fefd10c3587f63, cert 3a9c3867…92ed676b same key, package com.ibrahim.telenorquizauto. Dex contains Re-check strings.
- version.json updated to 2.6/code12 only after Release v2.6 APK re-download, SHA+cert verified.
- Not tested: real phone Re-check / false-claimed recovery / update tap.

## v2.7 (versionCode 13) — RELEASED 2026-12-24
Release: https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.7 — downloaded release APK verified: SHA-256 `56be176a0a894030b339d3dfed294028932e795faca96f3705b46322b2176b8c` matches local APK, 50,268 bytes, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` identical to v2.6, package `com.ibrahim.telenorquizauto` versionCode 13 / 2.7. Only after that, `version.json` updated to code 13 / 2.7.
- Video 2026-12-24 (22.7s, no audio): v2.6 Re-check and Claim both opened My Telenor, splash "Ufone Telenor / Ab Aik Network", toast "could not reach My Telenor Home" before Home loaded; Home then loaded with Rewards Zone, app already stopped. Second run same.
- Root cause: isLoading() did not match splash text or "Loading..." over partial Home; homeRecovery() finished instantly on any non-Home screen without bottom nav / failed Home tap.
- Fix: isLoading covers splash brand + any "loading" word; homeAction WAIT/GO/TAP_HOME/FINISH with 35s grace, Home tap max 2 after 2.5s, finish only after grace; already-on-Free-MBs routes to stage 1; Home signs broadened (Remaining Usage + Buy/Recharge).
- Audit fixes: doubled text+contentDescription labels collapsed (Free MBs/Play & Win/CLAIM/Next/Claim Now exact checks); answers-load failure no longer setFailure/stops Free MBs; wrong-package grace 12s->25s; quiz entry Start/Play Now button handled in Play stage; Free tile contains-fallback on Home only.
- Tests 139 passed. Build 2.7 code13, 50,268 bytes, SHA-256 56be176a0a894030b339d3dfed294028932e795faca96f3705b46322b2176b8c, cert 3a9c3867...92ed676b same key, package com.ibrahim.telenorquizauto.
- version.json updated to 2.7/code13 only after Release v2.7 APK re-download, SHA+cert verified.
- Not tested: real phone claim.

## v2.8 (versionCode 14) — RELEASED 2026-12-24
Release: https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.8 — downloaded release APK verified: SHA-256 `1f074a7891410e75ae7eb9181bcc93344a03e377769e9700744399e0ae096127` matches local APK, 50,268 bytes, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` identical to v2.7, package `com.ibrahim.telenorquizauto` versionCode 14 / 2.8. Only after that, `version.json` updated to code 14 / 2.8.
- Plan: `V2.8-PLAN.md` (Ibrahim approved 2026-12-24). App-only "Free MBs" button runs ONLY Free MBs automation then mobile home/stop, no quiz, no answers load. App-only "Play & Win" button runs ONLY quiz automation then mobile home/stop, no Free MBs.
- Main Claim MBs, Re-check, widget unchanged (MODE_ALL full run; widget file untouched). Minimal mode parameter (`QuizLogic.MODE_ALL/FREE/QUIZ`, stored `run_mode`) reusing existing stages: FREE home->stage 0/1 only, QUIZ home->stage 2/3 only; wrong-part start screens back out via existing verified Back (capped), never claim the other part. Claimed proof rules unchanged; single-part success = own part proof only (other part never reported failed), single-part failure updates only that part's failure record. Single-launch guard and forbidden/Claim-Now rules unchanged.
- Single buttons show tick + disabled on own part proof, ellipsis while own mode runs, disabled while any run. Start blocked only by own part proof.
- Tests: `./run-tests.sh` -> **180 passed** (139 previous + 41 new mode tests: routing stages, start-blocked per part, single success, labels/enabled, ALL rules preserved).
- Build: `./build-manual.sh` -> Telenor Quiz Auto 2.8 (14), 50,268 bytes, package `com.ibrahim.telenorquizauto`, signing cert SHA-256 `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b` same key. Local APK SHA-256 `1f074a7891410e75ae7eb9181bcc93344a03e377769e9700744399e0ae096127`. Dex contains Free MBs / Play & Win button + only-mode strings.
- version.json updated to 2.8/code14 only after Release v2.8 APK re-download, SHA+cert verified.
- Not tested: real phone single-part runs / update tap.

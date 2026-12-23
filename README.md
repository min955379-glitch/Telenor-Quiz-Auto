# Telenor Quiz Auto
Simple premium Android app (Private DNS style: navy / gold / cream, light + dark, responsive dp layout): Start/Stop, mode selector, home-screen widget.

## v2.0 flow
START first checks Accessibility is **really ON** (`Settings.Secure` enabled-services list, not a saved flag) — if OFF, it does not run and opens the guide/settings. Then it loads today answers (up to **10**), brings My Telenor to front, backs safely to Home/Rewards Zone if any other screen was open, then Rewards Zone → Free MBs collect/claim if available → back → Play & Win → quiz/Test Your Skills → answers + Next → Claim → proof screen → back home → auto STOP.

Safety rules:
- Never Buy Now / EasyLoad / Recharge / packages. Never ad **CLAIM NOW** (removed from claim buttons, forbidden everywhere).
- **Claimed is marked only on a proof screen** (already availed/collected, tomorrow's reward, You Win / congratulations + reward, already played). Tapping a button alone never marks claimed.
- Each scroll is checked: if the screen does not change, it counts as stuck. Content tiles are tapped only when fully visible **above the bottom navigation bar**; a tile behind the bar is scrolled into view first.
- Every Back is verified (screen must change). If not: on-screen back arrow → Home tab → reopen My Telenor → honest stop.
- Timed Handler loop re-checks static screens, with per-stage timeouts, no-progress retries (max 3), and a 4-minute overall limit.
- Quiz questions are matched to today answers by **`question_text` similarity**. If the match is unsure, ambiguous, or the correct option is missing/duplicated, the app stops instead of guessing. (Answers with empty `question_text` fall back to order — documented, logged.)

## Modes
- **Accessibility** (recommended): full flow above.
- **Direct (Shizuku)** — honest limit: this build detects Shizuku install + permission (`moe.shizuku.privileged.api`, `API_V23` permission) and guides the user / requests permission, but it has **no Shizuku API library / UserService binder, so it cannot inject taps** into My Telenor. START in Direct mode explains this and asks before switching to Accessibility; it never pretends to run and never switches silently.

## Widget
Long-press home screen → Widgets → Telenor Quiz Auto. Small Start/Stop + status (Running/Stopped, claimed today), resizable horizontally and vertically. Widget Start opens the app and runs the same mode/Accessibility gate; widget Stop stops directly.

## Answers
`answers.json` in this repo (raw GitHub). App checks date = today (Asia/Karachi); stale answers refused, manual fallback (up to 10 lines) shown. Daily quiz is 10 answers; 1–10 accepted, more refused.
Daily update: after verifying Telenor answers each morning, update `answers.json` date + answers **with `question_text` for each** (preferred, enables similarity matching) and push to `main`. App loads on START — no APK update needed. Script (order-only fallback, empty `question_text`): `./update-answers.sh YYYY-MM-DD "A1" ... "A10"` then push.

## Version / build / release
- Single source of truth: `Config.java` (`VERSION_CODE=6`, `VERSION_NAME="2.0"`). `build-manual.sh` and the release workflow read the version from Config only.
- Build: `./build-manual.sh`. Tests: `./run-tests.sh` (must pass; workflow does not ignore failures).
- `build-manual.sh` **fails if `build-manual.keystore` is missing** — it never creates a new key (a new key would break update-over-old installs). Signing cert SHA-256 must stay `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b`.
- Release workflow runs only on a `v*` tag or manual dispatch (pushing the update-metadata file alone does not release). App update check uses `version.json` + GitHub Release APK; app downloads, SHA-256 verifies, user presses Install.

No root/password/OTP/captcha bypass. Stops on login/OTP/payment/captcha.
Honest limit: Telenor UI can change; real-phone test needed. Auto-claim may break Telenor rules — account risk is user's decision.

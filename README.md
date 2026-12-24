# Telenor Quiz Auto

Android app for Muhammad Ibrahim. It automates the daily free-MB tasks in the
**My Telenor** app so he does not have to tap through them by hand every day
on every phone.

**Current release: v2.9 (versionCode 15)** —
https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/tag/v2.9

Direct APK:
https://github.com/min955379-glitch/Telenor-Quiz-Auto/releases/download/v2.9/TelenorQuizAuto.apk

> **New here (human or AI)? Read these first, in this order:**
> 1. This README — what the app is and how it works.
> 2. [`PLAN.md`](PLAN.md) — the exact goal, why we are building it, and the rules that must never break.
> 3. [`ROADMAP.md`](ROADMAP.md) — what is done, what is going on now, and what is planned next.
> 4. [`PROGRESS.md`](PROGRESS.md) — version-by-version history, verification records, and open tests.
> 5. [`CHANGELOG.md`](CHANGELOG.md) — short user-facing change list per version.

## What the app does

One tap runs the whole daily job inside My Telenor using Android
Accessibility:

1. Checks Accessibility is **really ON** (reads `Settings.Secure`
   enabled-services, not a saved flag). If OFF, it does not run and opens the
   setup guide instead.
2. Opens My Telenor **once, directly** and waits through the splash /
   loading screens until Home is really loaded.
3. Scrolls to **Rewards Zone → Free MBs**, scrolls down to today's yellow
   **CLAIM** button, taps it, and waits for proof (tomorrow's-reward timer
   or availed state). "Tap Below to Claim" is claimable, **not** proof.
4. Goes back, opens **Play & Win** quiz, answers the 5 daily questions using
   today's answers (matched by question text, never guessed), taps Next each
   time, then **Claim Now** on the result screen, waits for the
   "received the reward" proof, taps the **X**, and returns to the mobile
   home screen and stops.

### Buttons

- **Claim MBs** (main button, app + home-screen widget): full run —
  Free MBs **and** Play & Win quiz. Shows **Claimed ✓** only when **both**
  parts have real proof. Tap while claiming cancels.
- **Re-check** (always visible in the app, even when Claimed ✓ shows):
  clears saved claimed proof and reruns the full check/claim. This is the
  recovery for a false "Claimed".
- **Free MBs** (app only): runs **only** the Free MBs automation, then home
  and stop. No quiz, no answers load.
- **Play & Win** (app only): runs **only** the quiz automation, then home
  and stop. No Free MBs.
- **Widget**: one button, same states as Claim MBs. Tap starts directly
  through the running Accessibility service — only My Telenor opens, the app
  itself does not. If Accessibility is OFF, the tap opens the app setup
  card. Existing widgets keep working after updates (same provider).
- Setup card + Accessibility button show only while Accessibility is OFF.
  Manual answers and **Check for update** live in the closed **More**
  section. Long-press the version number to copy a redacted debug report.
- Design: navy / amber / cream, light + dark (vector sun/moon toggle),
  responsive dp layout for small and large phones and large fonts.

## Daily answers (no app update needed)

The quiz has **5 questions per day**. Answers live in
[`answers.json`](answers.json) in this repo. On each run the app downloads
the file fresh (cache-buster + no-cache), refuses it unless `date` is today
(Asia/Karachi), and matches each question by **`question_text`** to pick
`correct_text`. If a match is unsure, ambiguous, or the correct option is
missing/duplicated, the app **stops instead of guessing** — the quiz allows
only one try per day.

`answers.json` format (field names must never change):

```json
{
  "date": "YYYY-MM-DD",
  "answers": [
    {"question_no": 1, "question_text": "real question text", "correct_text": "answer"}
  ]
}
```

Daily process (Ibrahim's schedule, Pakistan time): 05:30 get today's 5
questions/answers verified from multiple same-day sources (never
yesterday's; upload nothing if unsure), 06:00 approval request to Ibrahim,
07:00 reminder only if not approved, then upload only `answers.json` to
`main` and read the public raw file back to verify:
https://raw.githubusercontent.com/min955379-glitch/Telenor-Quiz-Auto/main/answers.json

## Auto-update (must never break)

Ibrahim cannot manually install every version (each manual install means
re-enabling restricted settings), so **every change must arrive through
in-app auto-update**:

- Package name stays `com.ibrahim.telenorquizauto`.
- Same signing key forever. Never create a new key; never put the key in
  chat or in this public repo. `build-manual.sh` fails if the keystore is
  missing instead of creating one. Signing cert SHA-256:
  `3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b`.
- `versionCode` increases every release; version lives only in
  `Config.java` (`VERSION_CODE` / `VERSION_NAME`).
- Never move/rename `version.json`, `answers.json`, this repo, or the
  `main` branch, and never change their fields.
- Release order, always: build → test → upload APK to GitHub Releases →
  download it again → verify SHA-256 + signature + package + version →
  **only then** update `version.json` last. If any check fails or the old
  key is unavailable, stop and tell Ibrahim; do not touch `version.json`.
- The app auto-checks for updates on every open/resume (fresh fetch, no
  cache) and shows an "Update X is available / Install update" banner. Tap
  downloads the APK, verifies SHA-256, and opens the system Install screen.
  Android still needs Ibrahim's Install tap — silent install is not
  possible for a normal app.

## Safety rules in the automation

- **Never** tap Buy / Buy Now / EasyLoad / Recharge / packages / Subscribe /
  Loan, and never tap advert content (popups close via X / Not now / Back).
- **Claim Now** is allowed only on a confirmed screen: the Free MBs reward
  card, or the quiz result after our own 5 answers. It is blocked on Home,
  popups, and everywhere else, because adverts use the same words.
- **Claimed is marked only on proof screens**, never on a button tap alone.
  Free MBs and Quiz proof are tracked separately; Claimed ✓ needs both.
  A single-part button updates only that part's proof/failure.
- Every scroll and Back is verified (screen must change); tiles are tapped
  only when fully visible above the bottom navigation bar; timed loop with
  retry limits and timeouts — the app must never hang or loop forever.
- If My Telenor is already open on another screen, the app backs out to
  Home and continues. Already-claimed states show a small message and stop
  cleanly. Urdu account language is detected and reported (choose English).
- No root, no password/OTP/captcha bypass. Stops on login/OTP/payment.
- Honest limit: My Telenor's UI can change; unit/fake-screen tests are not
  proof. A build is only "working" after Ibrahim tests it on a real phone.
  Auto-claim may break Telenor rules — Ibrahim was warned and approved;
  the account risk is his decision.

## Build and test

- Build: `./build-manual.sh` (reads version from `Config.java` only).
- Tests: `./run-tests.sh` — must pass before any release (200+ passed at
  v2.10). The release workflow runs only on a `v*` tag or manual dispatch;
  pushing `version.json` alone does not release.
- Debug report: long-press the version number in the app. It contains app /
  Android version, screen size, current step, detected screen, both
  proofs/failures, last actions, and a redacted screen dump (phone numbers
  and balance removed). Ask for it before guessing at a real-phone failure.

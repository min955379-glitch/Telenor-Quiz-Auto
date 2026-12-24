# PLAN — Telenor Quiz Auto

This file is the standing plan for this repository. Any AI or developer who
opens this repo should read `README.md`, this file, `ROADMAP.md`, and
`PROGRESS.md` before changing anything. Together they state the exact goal,
why we are building it, what is done, what is going on, and what is planned.

## The exact goal

Build and keep working one small Android app, **Telenor Quiz Auto**, that
claims Ibrahim's daily free MBs in the **My Telenor** app automatically,
fast, and safely, on all of his phones:

1. **Free MBs** — open My Telenor, go to Rewards Zone → Free MBs, scroll
   down, tap today's CLAIM, verify proof.
2. **Play & Win quiz** — answer the 5 daily questions correctly (answers
   downloaded fresh each day, matched by question text), tap Claim Now on
   the result, verify proof, close with X.
3. Return to the mobile home screen and stop. Show **Claimed ✓** only when
   both parts have real proof.

One main **Claim MBs** button (app + home-screen widget) does both. The app
also has an always-visible **Re-check** button and two single-part buttons,
**Free MBs** and **Play & Win**, that each run only their own automation.

## Why we are building it

- Ibrahim claims these free MBs every day, on several phones. Doing it by
  hand is slow and easy to forget; the quiz allows only one try per day, so
  a wrong tap loses the reward.
- He cannot manually install every app version (each manual install means
  re-enabling security/restricted settings), so the app must update itself
  in-app from this repository. That is why this fresh public repo was
  created first, before the app, and why auto-update must never break.
- Daily quiz answers change every day, so answers are data
  (`answers.json`), not code: the app downloads today's answers and needs
  no update for a new day's quiz.
- Ibrahim was warned that auto-claiming may break Telenor rules and
  approved anyway (2026-12-23). The account risk is his decision; the app
  must still never touch money actions (Buy/Recharge/EasyLoad/packages/
  loan) and never guess a quiz answer.

## How it works (summary)

- Android **Accessibility service only** (Direct/Shizuku mode was removed
  in v2.1 — do not bring it back). Generic code for all phones: no
  brand/model checks; screens are found by text, content description, view
  structure, and bounds, and every action is verified by screen change.
- One timed loop (about every 450 ms): read screen → classify (Loading /
  Popup / Home / Free MBs / Play & Win / Quiz / Result / Login / Unknown) →
  do one safe action → wait and verify. Retry limits and timeouts on every
  step; always stop with a clear short message, never hang.
- My Telenor is opened **once, directly** per run (single-launch guard).
  Splash ("Ufone Telenor / Ab Aik Network") and loading screens are waited
  for, never treated as failure.
- Answers: fresh download of `answers.json`, today-only date check
  (Asia/Karachi), match by `question_text`, stop if unsure.
- Updates: fresh fetch of `version.json` on every app open, visible
  Install-update banner, SHA-256 verified download, system Install screen.

## Rules that must never break

### Auto-update (strictest rule)
- Same package `com.ibrahim.telenorquizauto`, same signing key forever
  (never a new key, never the key in chat or this public repo), higher
  `versionCode` every release, version only in `Config.java`.
- Never move/rename `version.json`, `answers.json`, this repo, or the
  `main` branch; never change their fields.
- Release order: build → test → upload APK to GitHub Releases → download
  again → verify SHA-256 + signature → update `version.json` **last**.
  Any failed check or missing old key = stop, tell Ibrahim, change nothing.
- Every future change must arrive through auto-update, and the auto-check
  banner must keep working. Test update from the version on his phones,
  not only a fresh install.

### Claim safety
- Never tap Buy / Buy Now / EasyLoad / Recharge / packages / Subscribe /
  Loan, and never tap advert content.
- "Claim Now" only on a confirmed Free MBs reward card or the quiz result
  after our own answers; blocked everywhere else.
- Claimed only on proof, tracked separately for Free MBs and Quiz;
  Claimed ✓ only when both are proven. Re-check must always be available
  to clear a false Claimed.
- Never guess a quiz answer. Unsure = stop and say why.
- Do not break anything that already works. Small, single-purpose changes;
  keep working automation logic untouched during UI work.

### Repository and process
- This app has its own repo. **Never touch Ibrahim's other repositories**
  for this app, and never change the Private DNS Toggle repo when studying
  its update system (read-only reference).
- Before coding a fix: look at Ibrahim's latest screenshots / screen
  recording / debug report — they are the truth about the current My
  Telenor UI. If a needed screen is missing, ask him; do not invent
  screens or labels.
- Plan first for bigger changes (see `V2.8-PLAN.md` as the example), then
  code, then test, then review the whole diff, then push and release in
  the order above. Update `PROGRESS.md` and `CHANGELOG.md` every release.
- Honest reporting: never say fixed / tested / works from unit tests
  alone. State what was tested, what was not, and that the real-phone
  verdict is Ibrahim's. Deliver a direct APK link, never a ZIP.
- Short, simple English in reports to Ibrahim.

### Daily answers operation
- 5 questions/day. 05:30 PKT get today's questions/answers (multi-source,
  same-day only, upload nothing if unsure) → 06:00 approval request →
  07:00 reminder only if not approved → upload only `answers.json` →
  verify the public raw file → message Ibrahim only if it fails.
- `answers.json` always carries real `question_text` for all 5 answers.

## Definition of done for any change

1. Tests pass (`./run-tests.sh`), including new tests for the change.
2. APK built with same package/key and higher versionCode.
3. Release published, APK re-downloaded and SHA/signature verified.
4. `version.json` updated last and raw file verified live.
5. `PROGRESS.md` + `CHANGELOG.md` updated; report to Ibrahim with direct
   APK link, what changed, what was tested, what is still untested.
6. Ibrahim's real-phone test is the final verdict.

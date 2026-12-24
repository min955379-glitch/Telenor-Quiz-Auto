# ROADMAP — Telenor Quiz Auto

Last updated: 2026-12-24. Current release: **v2.9 (versionCode 15)**.
Goal and rules: see [`PLAN.md`](PLAN.md). Full history and verification
records: see [`PROGRESS.md`](PROGRESS.md).

## Done

- **v1.x (2026-12-23)** — Fresh public repo created first; app with
  Start/Stop, light/dark, Accessibility + Direct modes, home-recovery,
  already-claimed handling; in-app auto-update from `version.json` +
  GitHub Releases working.
- **v2.0 (code 6)** — Scroll checks, no tapping tiles behind the bottom
  bar, verified Back navigation, timed retry/timeout loop, no advert
  taps, claimed only on proof, quiz matching by `question_text`,
  Accessibility really-ON check, resizable widget.
  Ibrahim confirmed: "Version 2.0 works well."
- **v2.1 (code 7)** — UI clean-up: Direct/Shizuku removed completely
  (Accessibility only), one **Claim MBs** button, setup card only while
  Accessibility is OFF, one-button widget that starts directly, navy/amber
  premium design, long-press version copies debug report.
- **v2.2 (code 8)** — Widget polish: title + one fully visible button,
  duplicate status text removed, responsive on small/large widgets.
- **v2.3 (code 9)** — Home-stuck detection fix, never tap Free MBs
  title/generic text, Claim Now only on confirmed screens, Free MBs and
  Quiz proof tracked separately (Claimed ✓ only on both), fuller redacted
  debug report.
- **Daily answers automation (2026-12-23)** — `answers.json` with real
  `question_text` for all 5 daily answers; 05:30 get answers, 06:00
  approval, 07:00 reminder if unapproved, upload + raw-file verify.
  App needs no update for a new day's answers.
- **v2.4 (code 10, 2026-12-24)** — Free MBs scrolls down fast to the yellow
  CLAIM ("Tap Below to Claim" is not proof); quiz taps Claim Now then X
  then home; faster verified clicks; widget/app opens My Telenor once,
  directly, no reopen/Back loop.
- **v2.5 (code 11)** — Auto-update check on every app open with fresh
  fetch and a visible Install-update banner (was manual-only and could
  serve a cached old `version.json`).
- **v2.6 (code 12)** — Always-visible **Re-check** button, even when
  Claimed ✓ shows; clears false claimed proof and reruns both parts.
- **v2.7 (code 13)** — Real-phone video fix: My Telenor splash/loading is
  waited for (35 s grace) instead of failing with "could not reach My
  Telenor Home"; doubled text+description labels handled; answers-load
  failure no longer stops the Free MBs claim. Ibrahim: "perfect, fully
  functional" (claim itself not tested that run — My Telenor was not
  responding / showing Free MBs).
- **v2.8 (code 14)** — Two app-only buttons: **Free MBs** runs only the
  Free MBs automation; **Play & Win** runs only the quiz automation.
  Main Claim MBs, Re-check, and widget unchanged. 180 tests passed,
  release verified, `version.json` live at 14/2.8.
- **Repo docs (2026-12-24)** — `README.md` rewritten to current state;
  `PLAN.md` and this `ROADMAP.md` added so any AI opening the repo knows
  the exact goal, why, what is done, what is going on, and what is
  planned. Docs only — no code or version change.

## Going on now

- **v2.10 (code 16, 2026-12-24)** — full audit bug-fix release integrated; Gradle build added; tests 200+ passed. Real-phone test pending.

- **v2.9 (code 15, 2026-12-24)** — Gemini 24-bug audit fix integrated; tests 209 passed; signed APK SHA-256 `ea6c01a40d2be2cdeec7adf1b315f90cfe5c4f172e3230aca919231fad9c6ccf`, same key. Real-phone test pending.

- **Real-phone testing of v2.8** — single-part Free MBs and Play & Win
  runs, plus the update tap from v2.7, are not yet confirmed on Ibrahim's
  phones. Until he confirms, do not claim v2.8 is proven on a real phone.
- **Daily answers** run every morning on the 05:30 / 06:00 / 07:00 PKT
  schedule above. Today's `answers.json` is dated 2026-12-24.
- My Telenor UI changes without notice (it already changed during
  2026-12-23/24). New screenshots/recording/debug report from Ibrahim are
  the source of truth before any flow fix.

## Planned next

Nothing is approved beyond the items below. Do not start unapproved
features; Ibrahim approves a short list first, then work begins.

1. **Confirm v2.8 on real phones** — Ibrahim tests Free MBs button, Play &
   Win button, main Claim, Re-check, widget, and auto-update banner on
   small and large phones. Fix only what his test shows, one verified fix
   at a time, same release order every time.
2. **Collect missing reference screens if a failure appears** — Play &
   Win before playing / Test Your Skills, quiz question, quiz result,
   Free MBs claimable-before-claim, plus the long-press-version debug
   report from the failing phone. Never invent these screens or labels.
3. **Keep daily answers reliable** — same-day verification, real
   `question_text`, upload only after approval, raw file read back.
   If answers are unsure, upload nothing and tell Ibrahim.
4. **Only if Ibrahim asks**: further speed work (verified clicks, no
   guessing), design polish, or new buttons. Each change follows
   `PLAN.md`: plan → code → test → review → release → `version.json`
   last → honest report.

## Not planned / do not do

- No Direct/Shizuku mode (removed in v2.1), no root, no password/OTP/
  captcha bypass, no silent install attempts.
- No tapping Buy/Recharge/EasyLoad/packages/loan or adverts, ever.
- No guessing quiz answers, no marking Claimed without proof.
- No new signing key, no package/branch/file renames, no touching
  Ibrahim's other repositories for this app.
- No claiming a build is fixed from unit tests alone.

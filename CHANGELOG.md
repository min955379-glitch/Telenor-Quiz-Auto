# Changelog
## 2.0 (versionCode 6) — built locally, not yet released
- Scroll checked after every scroll (stuck detection); content tiles tapped only when fully visible above the bottom navigation bar, otherwise scrolled into view first.
- Back verified by screen change; escalation: Back → on-screen back arrow → Home tab → reopen My Telenor → honest stop.
- Timed Handler loop re-checks static screens; per-stage timeouts, no-progress retries (max 3), 4-minute overall limit.
- Ad CLAIM NOW removed from claim buttons and forbidden everywhere. Claimed marked only on proof screens (already availed / You Win / already played), never on button tap.
- Daily quiz up to 10 answers, matched by question_text similarity; unsure/ambiguous/missing option stops instead of guessing. Empty question_text = documented order fallback.
- START checks Accessibility really ON via Settings.Secure before RUNNING; OFF blocks start with guide.
- Modes: Accessibility + Direct (Shizuku). Shizuku install/permission detection + guidance + permission request; honest limit — no Shizuku API library in this build, so no tap injection; START prompts before falling back, never silent, never fake RUNNING.
- Private DNS style navy/gold/cream light + dark; responsive dp layout (no raw px); resizable Start/Stop status widget.
- Version single source in Config.java (6 / 2.0); build-manual.sh reads it and fails if keystore missing (never creates a new key). Release workflow: no update-metadata push trigger, version from Config, tests must pass (no `|| true`).
## 1.4
- Free MBs already claimed: toast/status, back to Play & Win. Quiz already claimed: toast 2 sec, back to mobile home. Top status shows Claimed today after reopen (date saved).
## 1.3
- If My Telenor already open on any screen/settings, bring to front and back safely (max 8, Home tab if visible, relaunch if exited) until Home/Rewards Zone, then Free MBs -> Play & Win quiz flow. Never Buy/Recharge/EasyLoad.
## 1.2
- Free MBs collect, then Play & Win quiz answers, claim, home, auto stop.
- Answers and update check from this repo raw files.

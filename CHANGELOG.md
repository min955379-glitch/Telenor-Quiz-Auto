## v2.20 (versionCode 26) — Auto MBs Collect (Clean UNDO Release)
- Removed Zong 100% (code, widget, resources, permissions, queries, prefs keys, tests).
- Removed Private DNS Toggle 100% (all `com.ibrahim.privatednstoggle` classes, tests, widgets, Accessibility service, `phone_settings_map.json`, resources, Urdu/API35 overrides, `WRITE_SECURE_SETTINGS` & `ACCESS_NETWORK_STATE` permissions).
- Restored exact v2.16 Telenor-only behaviour: **Free MBs** and **Play & Win** only (`QuizLogic`, `QuizAccessibilityService`, `AnswersLoader`, `A11yCheck`, `UpdateFileProvider` byte-identical to v2.16).
- Renamed app everywhere visible to **Auto MBs Collect** (launcher label, titles, Accessibility label, widget label & header, setup instructions, debug report, update prompt, README).
- Added idempotent one-time v2.20 upgrade migration in `Store.migrate()` to clean orphaned Zong/DNS keys from `"tqa"`, delete `"dns"`/`"dns_debug"`/`"switch_history"`/`"dns_latency"` SharedPreferences files, and cancel legacy `JobScheduler` jobs `6102` and `6001`.
- Kept `current/answers.json` byte-for-byte unchanged, same package `com.ibrahim.telenorquizauto`, same signing cert pin, and same auto-update mechanism.

## v2.19 (versionCode 25) — MBs + DNS Collect
- Removed the broken v2.18 simplified DNS implementation completely (7 Java classes, 4 XML resources, AccessibilitySettings hook, orphaned `tqa` prefs keys).
- Embedded the complete **Private DNS Toggle v6.1.1** app directly inside `com.ibrahim.privatednstoggle` (36 core Java classes, bundled `phone_settings_map.json` OEM map, Urdu localization, dark/light themes, DoT latency probe, switch history, debug log, both `DnsWidget` and `SmallDnsWidget`).
- Renamed combined app to **MBs + DNS Collect** with one launcher icon and symmetric header switcher (`Private DNS` ↔ `← MBs`).
- Separated Accessibility into two isolated services: `QuizAccessibilityService` (My Telenor & MyZong only) and `DnsAccessibilityService` (Settings only).
- Fixed `DnsController.isAccessibilityOn` to match the exact `DnsAccessibilityService` component name (preventing false positives from `QuizAccessibilityService`).
- Excluded standalone `PrivateDNSToggle` updater classes; routed DNS Settings "Check for updates" to the single unified updater over `com.ibrahim.telenorquizauto`.
- Added `-A app/src/main/assets` to `build-manual.sh` and synced `app/build.gradle` to `versionCode 25` / `versionName '2.19'`.
- `answers.json` unchanged. `version.json` held until signed APK release.

## 2.13 (versionCode 19)
- Update signature-check fix: some phones returned no signing info for the downloaded APK, so genuine updates were refused as "signature mismatch". Checker now tries contents signers, signing history and legacy signatures against the same pinned cert. Same package/key; install over old version, no uninstall.

# Changelog
## 2.12 (versionCode 18)
- CLAIM fix: pick CLAIM button vertically aligned with today's DAY row (hidden availed-row buttons never tapped), gesture/action/row-coordinate retries x4, confirmation dialog. Background Back-to-Home up to 8. v2.11 API-first update check kept.
## 2.11 (versionCode 17) — update-check cache fix
- Root cause 24 Dec: raw.githubusercontent CDN caches version.json
  max-age=300 and ignores ?t= cache-buster, so v2.9 said "Already
  latest" minutes after v2.10 publish. Checker now tries GitHub API
  contents first (60s cache), raw URL fallback. Same package/key/fields.
## 2.10 (versionCode 16) — full bug-fix release
- Fixes every bug from the v2.9 audit: Gradle build added; scripts executable;
  AccessibilityNodeInfo recycling; update APK signature/package/version
  verification with pinned cert; widget receiver unexported + private token;
  synchronous commits for run state; claimStarting try/finally; remote answers
  never guessed from order; forbidden-word quiz answers tappable; Free/Quiz
  proof cross-marking guarded; stage-4 terminal guard; quiz progress persisted
  across service restarts; ALL-mode mid-quiz routing; update download SHA race
  fixed; lifecycle-safe activity threads; stricter screen/proof/login/popup
  detection; whole-word forbidden list (still blocks Buy/EasyLoad/Recharge/
  package/loan); timer-proof Back verification; redacted last_screen; throttled
  dumps; 1MB answer cap + strict validation; tolerant update versionCode;
  canonical provider paths; Android 14+ restricted-settings guidance; light
  status bar; rotation state save; multiline manual input; wrap_content
  buttons; tablet max width; widget failure line + per-widget PendingIntents;
  widget preview layout; CI test workflow; LICENSE; doc corrections. Same
  package, same version.json/answers.json flow and fields, same daily answers
  flow. Real-phone test pending — not claimed proven on device.
## 2.5 (versionCode 11) — signed release
- Signed APK released; downloaded release APK SHA-256 and cert verified
  identical to previous key; version.json updated last.
## 2.4 (versionCode 10) — release pipeline fix
- Release workflow fixes; tests green; same key/cert.
## 2.3 (versionCode 9) — reliability pass
- Stuck-scroll detection and Back verification hardening on real device.
## 2.9 (versionCode 15)
- Gemini audit fix (24 bugs): Play & Win header self-tap loop on quiz screen fixed, Question | 1/5 progress, disabled Next, Q5 Claim race, skip-popup, stale answers date, widget next-day reset, updater provider, and more. Tests 209 passed. Real-phone test pending — not claimed fixed.
## 2.8 (versionCode 14)
- Two app-only buttons under Re-check: "Free MBs" runs only Free MBs automation, then mobile home + stop (no quiz, no answers load). "Play & Win" runs only the quiz automation, then mobile home + stop (no Free MBs).
- Main Claim MBs, Re-check and widget unchanged (full Free MBs + Quiz). Proof rules unchanged; single-part runs update only that part's proof/failure. Single My Telenor launch and forbidden taps unchanged.
## 2.7 (versionCode 13)
- Real-phone video fix: My Telenor splash ("Ufone Telenor / Ab Aik Network") and "Loading..." partial Home are now waited for, not treated as failure. Home recovery waits up to 35s, taps Home tab max 2, finishes only after grace. Doubled text+description labels handled. Answers-load failure no longer stops Free MBs claim.
## 2.6 (versionCode 12)
- Always-visible Re-check button, even when Claimed: clears false claimed proof and reruns Free MBs + Quiz check/claim. Claimed only on real proof for both.
## 2.2 (versionCode 8) — Widget polish
- Widget shows title and one fully visible Claim button only; duplicate status text removed.
- Widget minimum/resize height and button padding fixed so the button is not clipped on small or large widgets.
- Automation and update logic unchanged.
## 2.1 (versionCode 7) — UI clean-up
- Direct/Shizuku mode removed completely (UI, code, permission); old mode choice migrated to Accessibility automatically.
- Clean main screen: one Claim MBs → Claiming… → Claimed ✓ button (proof only, disabled until next day, tap while claiming cancels, failure = one short reason + retry). Status lines, visible log and Copy debug button removed; long-press version copies debug report. Manual answers + Check for update in closed More section.
- Setup card + Accessibility button only while Accessibility is OFF.
- Widget: one button, same states, starts directly via Accessibility service without opening the app; OFF opens setup; existing widgets keep working.
- Vector sun/moon theme icon, premium rounded-card design, press effect, success vibration.
- Automation logic unchanged.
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

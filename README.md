# Telenor Quiz Auto
Simple premium Android app: Start/Stop, light/dark, Accessibility guide only. v1.4 flow: START brings My Telenor to front; if any other screen/settings was open, backs safely (max 8) to Home/Rewards Zone first, then -> Rewards Zone Free MBs collect/claim if available (never Buy Now/EasyLoad/Recharge/packages; already-availed detected) -> wait -> back -> Play & Win -> quiz/Test Your Skills -> correct answers + Next -> Claim/You Win -> back home -> auto STOP. Already-claimed toasts/status; top status shows Claimed today (saved date).
Answers: `answers.json` in this repo (raw GitHub). App checks date = today (Asia/Karachi); stale answers refused, manual fallback shown.
Daily update: after verifying Telenor answers each morning, update `answers.json` date + 5 answers and push to `main`. App loads on START — no APK update needed. Script: `./update-answers.sh YYYY-MM-DD "A1" "A2" "A3" "A4" "A5"` then push.
App update: `version.json` + GitHub Release APK. App checks, downloads, SHA-256 verifies, user presses Install.
No root/password/OTP/captcha bypass. Stops on login/OTP/payment/captcha. 3-minute limit.
Build: `./build-manual.sh`. Tests: `./run-tests.sh`.
Honest limit: Telenor UI can change; real-phone test needed. Auto-claim may break Telenor rules — account risk is user's decision.

#!/bin/sh
# Builds TelenorQuizAuto.apk from source. Requires: JDK 11+, Android SDK
# platform 35 + build-tools 35.0.0, and the ORIGINAL release keystore as
# build-manual.keystore (same key = updates install over old versions).
# Fixes C4: set -eu -o pipefail (sh) — signature/badging failures abort.
set -eu
cd "$(dirname "$0")"
if [ -n "${BASH_VERSION:-}" ]; then set -o pipefail; fi
JAVA_HOME="${JAVA_HOME:-$HOME/tools/jdk17}"
ANDROID_SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/tools/android-sdk}}"
# Fixes M29: fall back to whatever javac/java is on PATH if default missing.
if [ ! -d "$JAVA_HOME" ]; then
  JAVAC_BIN="$(command -v javac || true)"
  if [ -z "$JAVAC_BIN" ]; then echo "ERROR: no JDK found (set JAVA_HOME)" >&2; exit 1; fi
  JAVA_HOME="$(dirname "$(dirname "$JAVAC_BIN")")"
fi
BT="$ANDROID_SDK/build-tools/35.0.0"; JAR="$ANDROID_SDK/platforms/android-35/android.jar"
export JAVA_HOME; PATH="$JAVA_HOME/bin:$PATH"; export PATH
# Fixes M29: allow overriding build-tools/platform versions.
if [ ! -d "$BT" ] || [ ! -f "$JAR" ]; then
  BTVER="$(ls "$ANDROID_SDK/build-tools" 2>/dev/null | sort -V | tail -1 || true)"
  PLAT="$(ls "$ANDROID_SDK/platforms" 2>/dev/null | grep android- | sort -V | tail -1 || true)"
  if [ -n "$BTVER" ] && [ -n "$PLAT" ]; then
    BT="$ANDROID_SDK/build-tools/$BTVER"; JAR="$ANDROID_SDK/platforms/$PLAT/android.jar"
  fi
fi
if [ ! -d "$BT" ] || [ ! -f "$JAR" ]; then
  echo "ERROR: Android SDK platform/build-tools not found under $ANDROID_SDK" >&2
  echo "Install platform android-35 + build-tools 35.0.0, or set ANDROID_SDK_ROOT." >&2
  exit 1
fi
# Single source of truth: Config.java. Never hard-code version here.
CONFIG=app/src/main/java/com/ibrahim/telenorquizauto/Config.java
VERSION_CODE=$(sed -n 's/.*VERSION_CODE[[:space:]]*=[[:space:]]*\([0-9][0-9]*\).*/\1/p' "$CONFIG" | head -1)
VERSION_NAME=$(sed -n 's/.*VERSION_NAME[[:space:]]*=[[:space:]]*"\([^"]*\)".*/\1/p' "$CONFIG" | head -1)
if [ -z "$VERSION_CODE" ] || [ -z "$VERSION_NAME" ]; then
  echo "ERROR: could not read VERSION_CODE/VERSION_NAME from $CONFIG" >&2; exit 1
fi
# Fixes D10: sanity-check parsed values.
case "$VERSION_CODE" in ''|*[!0-9]*) echo "ERROR: bad VERSION_CODE '$VERSION_CODE'" >&2; exit 1;; esac
case "$VERSION_NAME" in ''|*[!0-9.]*) echo "ERROR: bad VERSION_NAME '$VERSION_NAME'" >&2; exit 1;; esac
# Never create a new signing key: a new key breaks update-over-old installs.
if [ ! -f build-manual.keystore ]; then
  echo "ERROR: build-manual.keystore is missing. Refusing to create a new key." >&2
  echo "Restore the original keystore (cert SHA-256 3a9c...ed676b) and build again." >&2
  exit 1
fi
KS_PASS="${KEYSTORE_PASSWORD:-android}"
K_PASS="${KEY_PASSWORD:-$KS_PASS}"
K_ALIAS="${KEY_ALIAS:-tqa}"
echo "Building MBs + DNS Collect $VERSION_NAME ($VERSION_CODE)"
WORK=build-manual; rm -rf "$WORK"; mkdir -p "$WORK/compiled" "$WORK/gen" "$WORK/classes" "$WORK/dex"
# Fixes M29: remove stale output first.
rm -f TelenorQuizAuto.apk "$WORK/aligned.apk" "$WORK/app.apk" "$WORK/unsigned.apk"
# Fixes C1/M29: robust manifest injection (works regardless of attribute
# order/whitespace after <manifest).
sed "s|<manifest|<manifest package=\"com.ibrahim.telenorquizauto\" android:versionCode=\"$VERSION_CODE\" android:versionName=\"$VERSION_NAME\"|" app/src/main/AndroidManifest.xml > "$WORK/AndroidManifest.xml"
# Fixes M29: verify injection happened.
grep -q "package=\"com.ibrahim.telenorquizauto\"" "$WORK/AndroidManifest.xml" || { echo "ERROR: manifest package injection failed" >&2; exit 1; }
grep -q "versionCode=\"$VERSION_CODE\"" "$WORK/AndroidManifest.xml" || { echo "ERROR: manifest versionCode injection failed" >&2; exit 1; }
"$BT/aapt2" compile --dir app/src/main/res -o "$WORK/compiled/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest "$WORK/AndroidManifest.xml" --java "$WORK/gen" -A app/src/main/assets --min-sdk-version 26 --target-sdk-version 35 -o "$WORK/unsigned.apk" "$WORK/compiled/res.zip"
find app/src/main/java "$WORK/gen" -name '*.java' > "$WORK/sources.txt"
# Fixes M29: --release 8 instead of deprecated -source/-target.
if javac --help 2>&1 | grep -q -- '--release'; then
  javac --release 8 -classpath "$JAR" -encoding UTF-8 -d "$WORK/classes" @"$WORK/sources.txt"
else
  javac -source 8 -target 8 -classpath "$JAR" -encoding UTF-8 -d "$WORK/classes" @"$WORK/sources.txt"
fi
(cd "$WORK/classes" && jar cf ../classes.jar .)
if java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --help >/dev/null 2>&1; then
  java -Xmx768m -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib "$JAR" --output "$WORK/dex" "$WORK/classes.jar"
else
  java -Xmx768m -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 26 --lib "$JAR" --pg-conf app/proguard-rules.pro --output "$WORK/dex" "$WORK/classes.jar"
fi
cp "$WORK/unsigned.apk" "$WORK/app.apk"
# Fixes M29: include ALL dex files (multidex-safe).
(cd "$WORK/dex" && zip -q -X ../app.apk classes*.dex)
"$BT/zipalign" -f -p 4 "$WORK/app.apk" "$WORK/aligned.apk"
# Fixes M29: prefer env-var passwords over pass: on command line where supported;
# apksigner requires an arg, so warn if default password is used.
if [ "$KS_PASS" = "android" ] && [ -z "${KEYSTORE_PASSWORD:-}" ]; then
  echo "WARNING: using default keystore password 'android'; set KEYSTORE_PASSWORD env instead." >&2
fi
"$BT/apksigner" sign --ks build-manual.keystore --ks-pass "pass:$KS_PASS" --key-pass "pass:$K_PASS" --ks-key-alias "$K_ALIAS" --out TelenorQuizAuto.apk "$WORK/aligned.apk"
# Fixes C4: verification failures now abort the build.
"$BT/apksigner" verify --print-certs TelenorQuizAuto.apk > "$WORK/verify.txt"
head -3 "$WORK/verify.txt"
# Fixes M29: assert package/version in the built APK.
BADGING=$("$BT/aapt2" dump badging TelenorQuizAuto.apk)
echo "$BADGING" | head -5
echo "$BADGING" | grep -q "package: name='com.ibrahim.telenorquizauto'" || { echo "ERROR: APK package mismatch" >&2; exit 1; }
echo "$BADGING" | grep -q "versionCode='$VERSION_CODE'" || { echo "ERROR: APK versionCode mismatch" >&2; exit 1; }
echo "$BADGING" | grep -q "versionName='$VERSION_NAME'" || { echo "ERROR: APK versionName mismatch" >&2; exit 1; }
# Fixes C5 note: warn if signing cert does not match pinned cert in Config.java.
CERT_LINE=$(grep -i "SHA-256 digest" "$WORK/verify.txt" | head -1 | sed 's/.*: *//;s/://g' | tr 'A-F' 'a-f')
EXPECTED=$(sed -n 's/.*EXPECTED_CERT_SHA256[[:space:]]*=[[:space:]]*"\([^"]*\)".*/\1/p' "$CONFIG" | head -1)
if [ -n "$CERT_LINE" ] && [ -n "$EXPECTED" ] && [ "$CERT_LINE" != "$EXPECTED" ]; then
  echo "ERROR: signing cert $CERT_LINE != pinned $EXPECTED. Updates will refuse this APK." >&2
  exit 1
fi
sha256sum TelenorQuizAuto.apk; ls -l TelenorQuizAuto.apk
echo "BUILD OK: TelenorQuizAuto.apk v$VERSION_NAME ($VERSION_CODE)"

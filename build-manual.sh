#!/bin/sh
set -eu; cd "$(dirname "$0")"
JAVA_HOME="${JAVA_HOME:-$HOME/tools/jdk17}"; ANDROID_SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/tools/android-sdk}}"
BT="$ANDROID_SDK/build-tools/35.0.0"; JAR="$ANDROID_SDK/platforms/android-35/android.jar"; export JAVA_HOME; PATH="$JAVA_HOME/bin:$PATH"; export PATH
# Single source of truth: Config.java. Never hard-code version here.
CONFIG=app/src/main/java/com/ibrahim/telenorquizauto/Config.java
VERSION_CODE=$(sed -n 's/.*VERSION_CODE[[:space:]]*=[[:space:]]*\([0-9][0-9]*\).*/\1/p' "$CONFIG" | head -1)
VERSION_NAME=$(sed -n 's/.*VERSION_NAME[[:space:]]*=[[:space:]]*"\([^"]*\)".*/\1/p' "$CONFIG" | head -1)
if [ -z "$VERSION_CODE" ] || [ -z "$VERSION_NAME" ]; then
  echo "ERROR: could not read VERSION_CODE/VERSION_NAME from $CONFIG" >&2; exit 1
fi
# Never create a new signing key: a new key breaks update-over-old installs.
if [ ! -f build-manual.keystore ]; then
  echo "ERROR: build-manual.keystore is missing. Refusing to create a new key." >&2
  echo "Restore the original keystore (cert SHA-256 3a9c...ed676b) and build again." >&2
  exit 1
fi
KS_PASS="${KEYSTORE_PASSWORD:-android}"
K_PASS="${KEY_PASSWORD:-$KS_PASS}"
K_ALIAS="${KEY_ALIAS:-tqa}"
echo "Building Telenor Quiz Auto $VERSION_NAME ($VERSION_CODE)"
WORK=build-manual; rm -rf "$WORK"; mkdir -p "$WORK/compiled" "$WORK/gen" "$WORK/classes" "$WORK/dex"
sed "s|<manifest |<manifest package=\"com.ibrahim.telenorquizauto\" android:versionCode=\"$VERSION_CODE\" android:versionName=\"$VERSION_NAME\" |" app/src/main/AndroidManifest.xml > "$WORK/AndroidManifest.xml"
"$BT/aapt2" compile --dir app/src/main/res -o "$WORK/compiled/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest "$WORK/AndroidManifest.xml" --java "$WORK/gen" --min-sdk-version 26 --target-sdk-version 35 -o "$WORK/unsigned.apk" "$WORK/compiled/res.zip"
find app/src/main/java "$WORK/gen" -name '*.java' > "$WORK/sources.txt"
javac -source 8 -target 8 -classpath "$JAR" -encoding UTF-8 -d "$WORK/classes" @"$WORK/sources.txt"
(cd "$WORK/classes" && jar cf ../classes.jar .)
java -Xmx768m -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 26 --lib "$JAR" --pg-conf app/proguard-rules.pro --output "$WORK/dex" "$WORK/classes.jar"
cp "$WORK/unsigned.apk" "$WORK/app.apk"; (cd "$WORK/dex" && zip -q -X ../app.apk classes.dex)
"$BT/zipalign" -f -p 4 "$WORK/app.apk" "$WORK/aligned.apk"
"$BT/apksigner" sign --ks build-manual.keystore --ks-pass "pass:$KS_PASS" --key-pass "pass:$K_PASS" --ks-key-alias "$K_ALIAS" --out TelenorQuizAuto.apk "$WORK/aligned.apk"
"$BT/apksigner" verify --print-certs TelenorQuizAuto.apk | head -3
"$BT/aapt2" dump badging TelenorQuizAuto.apk | head -5; sha256sum TelenorQuizAuto.apk; ls -l TelenorQuizAuto.apk
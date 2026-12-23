#!/bin/sh
set -eu; cd "$(dirname "$0")"
JAVA_HOME="${JAVA_HOME:-$HOME/tools/jdk17}"; ANDROID_SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/tools/android-sdk}}"
BT="$ANDROID_SDK/build-tools/35.0.0"; JAR="$ANDROID_SDK/platforms/android-35/android.jar"; export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"
WORK=build-manual; rm -rf "$WORK"; mkdir -p "$WORK/compiled" "$WORK/gen" "$WORK/classes" "$WORK/dex"
sed 's|<manifest |<manifest package="com.ibrahim.telenorquizauto" android:versionCode="4" android:versionName="1.3" |' app/src/main/AndroidManifest.xml > "$WORK/AndroidManifest.xml"
"$BT/aapt2" compile --dir app/src/main/res -o "$WORK/compiled/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest "$WORK/AndroidManifest.xml" --java "$WORK/gen" --min-sdk-version 26 --target-sdk-version 35 -o "$WORK/unsigned.apk" "$WORK/compiled/res.zip"
find app/src/main/java "$WORK/gen" -name '*.java' > "$WORK/sources.txt"
javac -source 8 -target 8 -classpath "$JAR" -encoding UTF-8 -d "$WORK/classes" @"$WORK/sources.txt"
(cd "$WORK/classes" && jar cf ../classes.jar .)
java -Xmx768m -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 26 --lib "$JAR" --pg-conf app/proguard-rules.pro --output "$WORK/dex" "$WORK/classes.jar"
cp "$WORK/unsigned.apk" "$WORK/app.apk"; (cd "$WORK/dex" && zip -q -X ../app.apk classes.dex)
"$BT/zipalign" -f -p 4 "$WORK/app.apk" "$WORK/aligned.apk"
if [ ! -f build-manual.keystore ]; then keytool -genkeypair -keystore build-manual.keystore -storepass android -keypass android -alias tqa -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Telenor Quiz Auto" >/dev/null 2>&1; fi
"$BT/apksigner" sign --ks build-manual.keystore --ks-pass pass:android --key-pass pass:android --ks-key-alias tqa --out TelenorQuizAuto.apk "$WORK/aligned.apk"
"$BT/apksigner" verify --print-certs TelenorQuizAuto.apk | head -3
"$BT/aapt2" dump badging TelenorQuizAuto.apk | head -5; sha256sum TelenorQuizAuto.apk; ls -l TelenorQuizAuto.apk

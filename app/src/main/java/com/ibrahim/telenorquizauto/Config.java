package com.ibrahim.telenorquizauto;
// Single source of truth for version. build-manual.sh and the release
// workflow read VERSION_CODE / VERSION_NAME from this file only.
// v2.10 (code 16): full bug-fix release. Same package, same URLs/fields.
final class Config{
 static final String TELENOR_PACKAGE="com.telenor.pakistan.mytelenor";
 static final String ANSWERS_URL="https://raw.githubusercontent.com/min955379-glitch/Telenor-Quiz-Auto/main/answers.json";
 static final String UPDATE_URL="https://raw.githubusercontent.com/min955379-glitch/Telenor-Quiz-Auto/main/version.json";
 static final int VERSION_CODE=16;
 static final String VERSION_NAME="2.10";
 static final int MAX_ANSWERS=10;
 // Pinned signing-cert SHA-256 (lowercase hex, no colons) for update APK
 // verification (C5). Must match the release keystore cert. If the key
 // ever changes, updates will (correctly) refuse to install.
 static final String EXPECTED_CERT_SHA256="3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b";
 static final String EXPECTED_PACKAGE="com.ibrahim.telenorquizauto";
}

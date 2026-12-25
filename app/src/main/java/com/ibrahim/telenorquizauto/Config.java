package com.ibrahim.telenorquizauto;
// Single source of truth for version. build-manual.sh and the release
// workflow read VERSION_CODE / VERSION_NAME from this file only.
// v2.13 (code 19): update signature-check fallback fix; v2.12 CLAIM fix kept. Same package/fields.
final class Config{
 static final String TELENOR_PACKAGE="com.telenor.pakistan.mytelenor";
 static final String ZONG_PACKAGE="com.zong.customercare";
 static final String ANSWERS_URL="https://raw.githubusercontent.com/min955379-glitch/Telenor-Quiz-Auto/main/answers.json";
 static final String UPDATE_URL="https://raw.githubusercontent.com/min955379-glitch/Telenor-Quiz-Auto/main/version.json";
 // v2.11: raw CDN caches version.json 5 min and ignores ?t= cache-buster
 // (proven 24 Dec: v2.9 said "Already latest" right after v2.10 publish).
 // GitHub API contents is fresher (60s); checker tries it first, raw fallback.
 static final String UPDATE_API_URL="https://api.github.com/repos/min955379-glitch/Telenor-Quiz-Auto/contents/version.json?ref=main";
 static final int VERSION_CODE=23;
 static final String VERSION_NAME="2.17";
 static final int MAX_ANSWERS=10;
 // Pinned signing-cert SHA-256 (lowercase hex, no colons) for update APK
 // verification (C5). Must match the release keystore cert. If the key
 // ever changes, updates will (correctly) refuse to install.
 static final String EXPECTED_CERT_SHA256="3a9c3867ac3bbd6a57586b2686f3b227274b9d22def94e765c9b0f4392ed676b";
 static final String EXPECTED_PACKAGE="com.ibrahim.telenorquizauto";
}

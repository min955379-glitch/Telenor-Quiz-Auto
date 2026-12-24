package com.ibrahim.telenorquizauto;
// Single source of truth for version. build-manual.sh and the release
// workflow read VERSION_CODE / VERSION_NAME from this file only.
final class Config{
 static final String TELENOR_PACKAGE="com.telenor.pakistan.mytelenor";
 static final String ANSWERS_URL="https://raw.githubusercontent.com/min955379-glitch/Telenor-Quiz-Auto/main/answers.json";
 static final String UPDATE_URL="https://raw.githubusercontent.com/min955379-glitch/Telenor-Quiz-Auto/main/version.json";
 static final int VERSION_CODE=14;
 static final String VERSION_NAME="2.8";
 static final int MAX_ANSWERS=10;
}

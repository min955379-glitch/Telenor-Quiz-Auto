#!/bin/sh
# Compiles and runs JVM unit tests for MBs + DNS Collect (v2.19).
# Runs QuizLogicTest (Telenor + Zong + v2.19 checks).
# For all 24 PrivateDNSToggle JUnit unit tests, run: ./gradlew testDebugUnitTest
set -eu
cd "$(dirname "$0")"
JAVA_HOME="${JAVA_HOME:-$HOME/tools/jdk17}"
if [ ! -d "$JAVA_HOME" ]; then
  JAVAC_BIN="$(command -v javac || true)"
  if [ -z "$JAVAC_BIN" ]; then
    JAVAC_BIN=/usr/bin/javac
  fi
  JAVA_HOME="$(dirname "$(dirname "$JAVAC_BIN")")"
fi
PATH="$JAVA_HOME/bin:$PATH"; export PATH
rm -rf build-test; mkdir -p build-test
javac -encoding UTF-8 -d build-test \
  app/src/main/java/com/ibrahim/telenorquizauto/Config.java \
  app/src/main/java/com/ibrahim/telenorquizauto/QuizLogic.java \
  app/src/main/java/com/ibrahim/telenorquizauto/ZongLogic.java \
  app/src/test/java/com/ibrahim/telenorquizauto/QuizLogicTest.java
java -cp build-test com.ibrahim.telenorquizauto.QuizLogicTest
if [ -x ./gradlew ]; then
  ./gradlew testDebugUnitTest
else
  echo "INFO: Run 'gradle testDebugUnitTest' (or Android Studio) to execute all 24 PrivateDNSToggle JUnit tests."
fi

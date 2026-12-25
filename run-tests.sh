#!/bin/sh
# Compiles and runs the JVM unit tests (QuizLogic + Config, plus any new
# pure-Java tests). Fixes C2: works via `./run-tests.sh` or `sh run-tests.sh`.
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
TESTS="$(find app/src/test/java -name '*.java')"
javac -encoding UTF-8 -d build-test \
  app/src/main/java/com/ibrahim/telenorquizauto/Config.java \
  app/src/main/java/com/ibrahim/telenorquizauto/QuizLogic.java \
  app/src/main/java/com/ibrahim/telenorquizauto/ZongLogic.java \
  app/src/main/java/com/ibrahim/telenorquizauto/DnsProfiles.java \
  app/src/main/java/com/ibrahim/telenorquizauto/DnsState.java \
  app/src/main/java/com/ibrahim/telenorquizauto/DirectSwitch.java \
  $TESTS
java -cp build-test com.ibrahim.telenorquizauto.QuizLogicTest

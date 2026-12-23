#!/bin/sh
set -eu; cd "$(dirname "$0")"; JAVA_HOME="${JAVA_HOME:-$HOME/tools/jdk17}"; PATH="$JAVA_HOME/bin:$PATH"; export PATH
mkdir -p build-test
javac -encoding UTF-8 -d build-test \
  app/src/main/java/com/ibrahim/telenorquizauto/Config.java \
  app/src/main/java/com/ibrahim/telenorquizauto/QuizLogic.java \
  app/src/test/java/com/ibrahim/telenorquizauto/QuizLogicTest.java
java -cp build-test com.ibrahim.telenorquizauto.QuizLogicTest

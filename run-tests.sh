#!/bin/sh
set -eu; cd "$(dirname "$0")"; JAVA_HOME="${JAVA_HOME:-$HOME/tools/jdk17}"; export PATH="$JAVA_HOME/bin:$PATH"
mkdir -p build-test; javac -d build-test app/src/main/java/com/ibrahim/telenorquizauto/QuizLogic.java app/src/test/java/com/ibrahim/telenorquizauto/QuizLogicTest.java
java -cp build-test com.ibrahim.telenorquizauto.QuizLogicTest

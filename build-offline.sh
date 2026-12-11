#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p build/classes
javac -encoding UTF-8 --release 21 -d build/classes src/main/java/dayflow/*.java
jar --create --file build/dayflow.jar --main-class dayflow.Main -C build/classes . -C src/main/resources .
if [ "${1:-}" = test ]; then
 javac -encoding UTF-8 --release 21 -cp build/classes -d build/classes src/test/java/dayflow/SelfTest.java
 java -Djava.awt.headless=true -cp build/classes:src/main/resources dayflow.SelfTest
fi

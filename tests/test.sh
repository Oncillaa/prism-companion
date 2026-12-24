#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."; TD="$(mktemp -d)"; chmod 700 "$TD"
openssl req -new -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=Prism-Test -addext "subjectAltName=IP:192.168.7.20" -keyout "$TD/test.key" -out "$TD/test.crt" >/dev/null 2>&1
if command -v javac >/dev/null;then javac -encoding UTF-8 -cp "$JSON_JAR:libs/core-3.5.3.jar" -d "$TD" java/com/toha/prismcompanion/Wire.java java/com/toha/prismcompanion/ScanCodec.java tests/WireTest.java tests/ScannerTest.java;else java -jar "$ECJ" -nowarn -17 -proc:none -encoding UTF-8 -cp "$JSON_JAR:libs/core-3.5.3.jar" -d "$TD" java/com/toha/prismcompanion/Wire.java java/com/toha/prismcompanion/ScanCodec.java tests/WireTest.java tests/ScannerTest.java;fi
java -cp "$TD:$JSON_JAR" com.toha.prismcompanion.WireTest "$TD/test.crt"

java -Djava.awt.headless=true -cp "$TD:$JSON_JAR:libs/core-3.5.3.jar" com.toha.prismcompanion.ScannerTest "$@"

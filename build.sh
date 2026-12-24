#!/usr/bin/env bash
# Requires Java runtime 17+, javac or ECJ, build-tools 35.0.0, android.jar API 35.
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?set path to android-35/android.jar}" "${TOOLS:?set path to build-tools/35.0.0}" "${PRISM_KEYSTORE:?owner signing PKCS12}" "${PRISM_PASS_FILE:?file with keystore password}"
echo "8d8064c1636fdaef7189dd9055c7d59950a8940a12f2293956446ec3c109fd82  libs/core-3.5.3.jar" | sha256sum -c -
B="$(mktemp -d)"; mkdir -p "$B/gen" "$B/classes" "$B/dex" "../deliver"
"$TOOLS/aapt2" compile --dir res -o "$B/resources.zip"
"$TOOLS/aapt2" link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -A assets --java "$B/gen" -o "$B/base.apk" "$B/resources.zip"
if command -v javac >/dev/null;then javac -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR:libs/core-3.5.3.jar" -d "$B/classes" $(find java "$B/gen" -name '*.java');else java -jar "${ECJ:?path to Eclipse compiler jar}" -nowarn -8 -proc:none -encoding UTF-8 -cp "$ANDROID_JAR:libs/core-3.5.3.jar" -d "$B/classes" $(find java "$B/gen" -name '*.java');fi
(cd "$B/classes" && zip -q -r "$B/classes.jar" .)
"$TOOLS/d8" --min-api 26 --release --lib "$ANDROID_JAR" --output "$B/dex" "$B/classes.jar" libs/core-3.5.3.jar
(cd "$B/dex" && zip -q -0 "$B/base.apk" classes.dex)
"$TOOLS/zipalign" -f -p 4 "$B/base.apk" "$B/aligned.apk"
"$TOOLS/apksigner" sign --ks "$PRISM_KEYSTORE" --ks-key-alias prism --ks-pass "file:$PRISM_PASS_FILE" --v4-signing-enabled false --out ../deliver/Prism-Companion-1.2.apk "$B/aligned.apk"
"$TOOLS/apksigner" verify --verbose --print-certs ../deliver/Prism-Companion-1.2.apk

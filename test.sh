#!/bin/bash
set -eu
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME}"
D=$(ls -td .build-* | head -1)
if [ ! -f InkPad.apk ] || [ ! -f "$D/app.jar" ]; then echo "Run ./build.sh first"; exit 1; fi
BASE="$PWD"
mkdir -p .test
cd .test
if [ ! -d deps ]; then
  mvn -B -ntp -f ../tests/pom.xml org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies -DoutputDirectory="$PWD/deps"
fi
J=android-all-instrumented-15-robolectric-12650502-i7.jar
if [ ! -f "deps/$J" ]; then
  curl -fLsS "https://repo.maven.apache.org/maven2/org/robolectric/android-all-instrumented/15-robolectric-12650502-i7/$J" -o "deps/$J"
fi
for i in deps/*.aar; do unzip -p "$i" classes.jar > "$i.jar"; done
mkdir -p testclasses/com/android/tools
printf 'android_resource_apk=%s/InkPad.apk\nandroid_merged_manifest=%s/AndroidManifest.xml\nandroid_custom_package=ink.pad.local\n' "$BASE" "$BASE" > testclasses/com/android/tools/test_config.properties
javac --release 11 -proc:none -encoding UTF-8 -cp "$ANDROID_HOME/platforms/android-36/android.jar:deps/*:../$D/classes" -d testclasses ../tests/*.java
java --add-opens=java.base/java.io=ALL-UNNAMED -Drobolectric.offline=true -Drobolectric.dependency.dir="$PWD/deps" -cp "testclasses:../$D/classes:deps/*" org.junit.runner.JUnitCore ink.pad.local.InkTest

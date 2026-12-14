#!/bin/sh
set -eu
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to an Android SDK with platform 36 and build tools 36.0.0}"
BT="$ANDROID_HOME/build-tools/36.0.0"
JAR="$ANDROID_HOME/platforms/android-36/android.jar"
D=$(mktemp -d "$PWD/.build-XXXXXX")
mkdir -p "$D/gen" "$D/classes"
"$BT/aapt2" compile --dir res -o "$D/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml --java "$D/gen" -o "$D/base.apk" "$D/res.zip"
javac -encoding UTF-8 --release 11 -cp "$JAR" -d "$D/classes" src/ink/pad/local/*.java "$D"/gen/ink/pad/local/R.java
jar cf "$D/app.jar" -C "$D/classes" .
"$BT/d8" --min-api 29 --lib "$JAR" --output "$D" "$D/app.jar"
(cd "$D" && zip -q -0 base.apk classes.dex)
"$BT/zipalign" -f 4 "$D/base.apk" "$D/aligned.apk"
KEY="${INK_KEY:-$PWD/local.p12}"
if [ ! -f "$KEY" ]; then
  if [ -z "${INK_PASS:-}" ]; then umask 077; openssl rand -hex 24 > "$KEY.pass"; fi
  export INK_PASS="${INK_PASS:-$(cat "$KEY.pass")}"
  keytool -genkeypair -keystore "$KEY" -storetype PKCS12 -storepass:env INK_PASS -keyalg RSA -keysize 3072 -validity 10000 -alias ink -dname 'CN=InkPad Local'
else
  export INK_PASS="${INK_PASS:-$(cat "$KEY.pass")}"
fi
"$BT/apksigner" sign --ks "$KEY" --ks-pass env:INK_PASS --v4-signing-enabled false --out InkPad.apk "$D/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs InkPad.apk
"$BT/zipalign" -c 4 InkPad.apk
printf 'Build directory %s\n' "$D"

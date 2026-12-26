#!/usr/bin/env bash
# Builds the installable app: build/Habit-Tracker-2027.apk
#
# One-time setup on Ubuntu or Debian:
#   sudo apt install default-jdk aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
# Then run:
#   KEYSTORE_PASS=your-own-password bash build.sh
#
# The first run makes signing.keystore. Keep it private and never upload it.
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
KEY=${KEYSTORE:-signing.keystore}   # keep this file: updates must be signed with the same key
PASS=${KEYSTORE_PASS:?set KEYSTORE_PASS to your signing password}
OUT=build

rm -rf "$OUT" && mkdir -p "$OUT/gen" "$OUT/classes"

echo "1/5 resources"
aapt package -f -m -J "$OUT/gen" -M AndroidManifest.xml -S res -I "$ANDROID_JAR"

echo "2/5 compile"
javac -nowarn -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -d "$OUT/classes" \
    $(find src "$OUT/gen" -name '*.java')
dalvik-exchange --dex --min-sdk-version=24 --output="$OUT/classes.dex" "$OUT/classes"

echo "3/5 package"
aapt package -f -M AndroidManifest.xml -S res -A assets -I "$ANDROID_JAR" -F "$OUT/unsigned.apk"
(cd "$OUT" && aapt add unsigned.apk classes.dex > /dev/null)
zipalign -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "4/5 sign"
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storepass "$PASS" -keypass "$PASS" \
    -alias habit -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Habit Tracker"
apksigner sign --ks "$KEY" --ks-pass "pass:$PASS" --out "$OUT/Habit-Tracker-2027.apk" "$OUT/aligned.apk"

echo "5/5 check"
apksigner verify "$OUT/Habit-Tracker-2027.apk"
zipalign -c -p 4 "$OUT/Habit-Tracker-2027.apk"
rm "$OUT/unsigned.apk" "$OUT/aligned.apk"
ls -l "$OUT/Habit-Tracker-2027.apk"

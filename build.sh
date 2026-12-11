#!/usr/bin/env bash
# Build build/app.apk from AndroidManifest.xml + res/ + src/ (+ libs/*.jar) with plain SDK tools.
#   build.sh [app-dir]          env: ANDROID_HOME (required), API=34, MINSDK=24
# Needs: JDK 11+ (see SKILL.md about JDK 21+ and d8), zip, and in the SDK:
#   sdkmanager "platforms;android-34" "build-tools;34.0.0"
set -euo pipefail
cd "${1:-.}"

: "${ANDROID_HOME:?set ANDROID_HOME to your SDK root}"
API=${API:-34}
MINSDK=${MINSDK:-24}
BT=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
JAR="$ANDROID_HOME/platforms/android-$API/android.jar"
[ -f "$JAR" ] || { echo "missing $JAR  (sdkmanager \"platforms;android-$API\")" >&2; exit 1; }

LIBS=(); CP="$JAR"
for j in libs/*.jar; do
    [ -e "$j" ] || continue
    LIBS+=("$j"); CP="$CP:$j"
done

rm -rf build
mkdir -p build/obj build/dex

RES=()
if [ -d res ]; then
    "$BT/aapt2" compile --dir res -o build/res.zip
    RES=(build/res.zip)
fi
"$BT/aapt2" link -o build/app.unsigned.apk -I "$JAR" \
    --manifest AndroidManifest.xml \
    --min-sdk-version "$MINSDK" --target-sdk-version "$API" \
    ${RES[@]+"${RES[@]}"}

javac --release 8 -Xlint:-options -cp "$CP" -d build/obj $(find src -name '*.java')

"$BT/d8" --release --min-api "$MINSDK" --lib "$JAR" --output build/dex \
    $(find build/obj -name '*.class') ${LIBS[@]+"${LIBS[@]}"}
(cd build/dex && zip -q ../app.unsigned.apk classes.dex)

"$BT/zipalign" -f -p 4 build/app.unsigned.apk build/app.aligned.apk

[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore \
    -storepass android -keypass android -alias debug \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=debug"

"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android \
    --out build/app.apk build/app.aligned.apk

echo "built: $(pwd)/build/app.apk   (install: adb install -r build/app.apk)"

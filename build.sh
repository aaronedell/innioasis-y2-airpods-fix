#!/bin/sh
set -eu
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Set ANDROID_JAR to the API 19 android.jar}"
: "${BUILD_TOOLS:?Set BUILD_TOOLS to Android build-tools 34}"
: "${WORK:?Set WORK to an absolute temporary directory}"
out=$(mktemp -d "$WORK/build.XXXXXX")
mkdir "$out/classes"
javac -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -d "$out/classes" src/*.java
"$BUILD_TOOLS/d8" --lib "$ANDROID_JAR" --min-api 19 --output "$out" "$out"/classes/local/y2/discovery/*.class
"$BUILD_TOOLS/aapt" package -f -M AndroidManifest.xml -I "$ANDROID_JAR" -F "$out/unsigned.apk"
zip -q -j "$out/unsigned.apk" "$out/classes.dex"
"$BUILD_TOOLS/zipalign" 4 "$out/unsigned.apk" "$out/aligned.apk"
if [ ! -f "$WORK/test.jks" ]; then
    keytool -genkeypair -keyalg RSA -keysize 2048 -alias y2 -validity 5000 \
        -dname 'CN=Y2 Discovery Local Test' -keystore "$WORK/test.jks" \
        -storepass changeit -keypass changeit
fi
"$BUILD_TOOLS/apksigner" sign --ks "$WORK/test.jks" --ks-pass pass:changeit \
    --min-sdk-version 19 --v1-signing-enabled true --v4-signing-enabled false \
    --out "$WORK/Y2Discovery.apk" "$out/aligned.apk"
"$BUILD_TOOLS/apksigner" verify --min-sdk-version 19 --max-sdk-version 19 --verbose "$WORK/Y2Discovery.apk"

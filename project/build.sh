#!/bin/bash
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$HOME/workspace/tools/jdk17"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="$HOME/workspace/tools/android-sdk"
BT="$SDK/build-tools/34.0.0"
AJAR="$SDK/platforms/android-34/android.jar"
OUT="$HOME/workspace/your_files/golpo_studio/GolpoStudio.apk"
rm -rf build && mkdir -p build/res build/classes
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk -I "$AJAR" --manifest AndroidManifest.xml -A assets build/res.zip
find src -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 8 -target 8 -cp "$AJAR" -d build/classes @build/sources.txt
"$BT/d8" --lib "$AJAR" --output build/dex.zip $(find build/classes -name '*.class')
cd build
unzip -o -q dex.zip -d dexout
zip -q unsigned.apk -j dexout/classes.dex
cd ..
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f golpo.keystore ]; then
  PASS=$(head -c 18 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 20)
  keytool -genkeypair -keystore golpo.keystore -alias golpo -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass "$PASS" -keypass "$PASS" \
    -dname "CN=Golpo Studio, O=Sifat, C=BD" >/dev/null 2>&1
  printf 'keystore: golpo.keystore\nalias: golpo\npassword: %s\n' "$PASS" > KEYSTORE_INFO.txt
  chmod 600 KEYSTORE_INFO.txt golpo.keystore
fi
PASS=$(grep '^password:' KEYSTORE_INFO.txt | cut -d' ' -f2)
"$BT/apksigner" sign --ks golpo.keystore --ks-key-alias golpo \
  --ks-pass "pass:$PASS" --key-pass "pass:$PASS" --out "$OUT" build/aligned.apk
"$BT/apksigner" verify "$OUT" && echo "APK OK -> $OUT"
ls -la "$OUT"

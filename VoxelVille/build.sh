#!/usr/bin/env bash
# Builds VoxelVille.apk without Gradle, using Ubuntu/Debian's packaged Android tools:
#   sudo apt-get install -y android-sdk-platform-23 aapt dalvik-exchange zipalign apksigner openjdk-17-jdk
set -euo pipefail
cd "$(dirname "$0")"

SDK=${ANDROID_PLATFORM_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
OUT=build
KEYSTORE=${KEYSTORE:-keystore/voxelville.keystore}
KS_PASS=${KS_PASS:-voxelville}

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" dist

echo "1/5 Compiling resources"
aapt package -f -m -J "$OUT/gen" -M AndroidManifest.xml -S res -I "$SDK"

echo "2/5 Compiling Java"
javac -source 8 -target 8 -bootclasspath "$SDK" -encoding UTF-8 -nowarn -Xlint:-options \
  -d "$OUT/classes" $(find src "$OUT/gen" -name '*.java')

echo "3/5 Converting to DEX"
dalvik-exchange --dex --min-sdk-version=21 --output="$OUT/dex/classes.dex" "$OUT/classes"

echo "4/5 Packaging"
# resources.arsc must be stored uncompressed and 4-byte aligned for Android 11+.
aapt package -f -M AndroidManifest.xml -S res -I "$SDK" -0 arsc -F "$OUT/unaligned.apk" "$OUT/dex"
zipalign -f -p 4 "$OUT/unaligned.apk" "$OUT/aligned.apk"

echo "5/5 Signing"
if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -alias voxelville -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=VoxelVille, O=VoxelVille, C=US" >/dev/null 2>&1
fi
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --ks-key-alias voxelville \
  --min-sdk-version 21 --out dist/VoxelVille.apk "$OUT/aligned.apk"
apksigner verify dist/VoxelVille.apk
echo "Built dist/VoxelVille.apk ($(du -h dist/VoxelVille.apk | cut -f1))"

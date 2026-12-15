#!/usr/bin/env bash
# Compila o APK sem Android Studio/Gradle, usando as ferramentas do Debian/Ubuntu:
#   sudo apt-get install aapt android-sdk-platform-23 dalvik-exchange apksigner zipalign openjdk-17-jdk
# Saida: build/reino-dos-saltos.apk
set -euo pipefail
cd "$(dirname "$0")"

SDK=/usr/lib/android-sdk
JAR=$SDK/platforms/android-23/android.jar
DX=$SDK/build-tools/debian/dx
OUT=build

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "1/5 recursos"
aapt package -f -m -J "$OUT/gen" -M app/AndroidManifest.xml -S app/res -I "$JAR"

echo "2/5 java"
javac -source 8 -target 8 -Xlint:-options -encoding UTF-8 -bootclasspath "$JAR" -d "$OUT/classes" \
  $(find src/core src/android "$OUT/gen" -name '*.java')

echo "3/5 dex"
"$DX" --dex --min-sdk-version=21 --output="$OUT/dex/classes.dex" "$OUT/classes"

echo "4/5 empacotar"
aapt package -f -M app/AndroidManifest.xml -S app/res -I "$JAR" -F "$OUT/sem-assinatura.apk"
(cd "$OUT/dex" && aapt add ../sem-assinatura.apk classes.dex >/dev/null)
zipalign -f 4 "$OUT/sem-assinatura.apk" "$OUT/alinhado.apk"

echo "5/5 assinar"
KS=chave/reino-dos-saltos.jks
if [ ! -f "$KS" ]; then
  mkdir -p chave
  keytool -genkeypair -keystore "$KS" -alias reino -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass reinosaltos -keypass reinosaltos -dname "CN=Reino dos Saltos"
fi
apksigner sign --ks "$KS" --ks-pass pass:reinosaltos --key-pass pass:reinosaltos \
  --out "$OUT/reino-dos-saltos.apk" "$OUT/alinhado.apk"
apksigner verify "$OUT/reino-dos-saltos.apk"
ls -l "$OUT/reino-dos-saltos.apk"

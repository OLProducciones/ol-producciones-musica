#!/bin/bash
# Compila y firma la app. Requiere JDK 17 y Android SDK (build-tools 34.0.0, plataforma android-34).
# Variables de entorno obligatorias: KS_FILE (ruta de tu llave .jks) y KS_PASS (contraseña).
# Si instalas encima de la app oficial necesitas la llave original de ol producciones.
set -e
: "${KS_FILE:?Define KS_FILE con la ruta de tu llave}"; : "${KS_PASS:?Define KS_PASS con la contraseña de la llave}"
BT=${BT:-$HOME/android-sdk/build-tools/34.0.0}; AJ=${AJ:-$HOME/android-sdk/platforms/android-34/android.jar}
rm -rf out; mkdir -p out/classes
$BT/aapt2 link -o out/base.apk -I $AJ --manifest AndroidManifest.xml --min-sdk-version 21 --target-sdk-version 33
javac -encoding UTF-8 -source 8 -target 8 -cp $AJ -d out/classes $(find src -name '*.java')
$BT/d8 --lib $AJ --min-api 21 --output out out/classes/com/olproducciones/musica/*.class
cd out && cp base.apk app.apk && zip -q -j app.apk classes.dex && cd ..
$BT/zipalign -f 4 out/app.apk out/aligned.apk
$BT/apksigner sign --ks "$KS_FILE" --ks-pass env:KS_PASS --out out/ol-producciones-radio.apk out/aligned.apk
$BT/apksigner verify out/ol-producciones-radio.apk

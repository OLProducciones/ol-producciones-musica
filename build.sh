# Uso: KS_PASS=tu_clave bash build.sh  (crea ks.jks si no existe; NO subas ks.jks al repositorio)
set -e
export JAVA_HOME=$(ls -d ~/jdk-17*); export PATH=$JAVA_HOME/bin:$PATH
BT=~/android-sdk/build-tools/34.0.0; AJ=~/android-sdk/platforms/android-34/android.jar
cd "$(dirname "$0")"; rm -rf out; mkdir -p out/classes
$BT/aapt2 link -o out/base.apk -I $AJ --manifest AndroidManifest.xml --min-sdk-version 21 --target-sdk-version 33
javac -encoding UTF-8 -source 8 -target 8 -cp $AJ -d out/classes $(find src -name '*.java') 2>&1 | grep -v warning || true
$BT/d8 --lib $AJ --min-api 21 --output out out/classes/com/olproducciones/musica/*.class
cd out && cp base.apk app.apk && zip -q -j app.apk classes.dex && cd ..
$BT/zipalign -f 4 out/app.apk out/aligned.apk
[ -f ks.jks ] || keytool -genkeypair -keystore ks.jks -alias k -keyalg RSA -keysize 2048 -validity 10000 -storepass "$KS_PASS" -keypass "$KS_PASS" -dname "CN=OL Producciones" 
$BT/apksigner sign --ks ks.jks --ks-pass env:KS_PASS --out out/OL-Producciones-Musica-v1.7.apk out/aligned.apk
$BT/apksigner verify out/OL-Producciones-Musica-v1.7.apk && ls -la out/*.apk

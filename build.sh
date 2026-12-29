#!/bin/bash
set -eu
B=${TOOLS:-$ANDROID_HOME/build-tools/35.0.0}
A=${PLATFORM:-$ANDROID_HOME/platforms/android-35/android.jar}
D=$(mktemp -d)
mkdir "$D/classes"
"$B/aapt2" compile --dir res -o "$D/res.zip"
"$B/aapt2" link -I "$A" --manifest AndroidManifest.xml -o "$D/base.apk" "$D/res.zip"
java -jar "$ECJ" -proc:none -1.8 -bootclasspath "$A:$B/core-lambda-stubs.jar" -d "$D/classes" *.java
"$B/d8" --min-api 26 --lib "$A" --output "$D" "$D"/classes/dev/gtech/shockindex/*.class
(cd "$D" && zip -q base.apk classes.dex)
"$B/zipalign" 4 "$D/base.apk" "$D/aligned.apk"
"$B/apksigner" sign --ks ../shock.p12 --ks-pass file:../signing-password.txt --out ShockIndex.apk "$D/aligned.apk"
"$B/apksigner" verify --verbose ShockIndex.apk

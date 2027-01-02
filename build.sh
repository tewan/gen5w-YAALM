#!/bin/bash
# Builds dist/gen5w-yaalm-<version>.zip. On Ubuntu 24.04, once, as root:
#   apt-get install openjdk-21-jdk-headless dalvik-exchange libandroid-23-java python3
set -e
cd "$(dirname "$0")"
android=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
t=$(mktemp -d)
trap 'rm -rf "$t"' EXIT
mkdir "$t/main" "$t/test"
javac --release 8 -Xlint:-options -cp "$android" -d "$t/main" src/gen5w/ambient/*.java
javac --release 8 -Xlint:-options -cp "$t/main:$android" -d "$t/test" test/gen5w/ambient/*.java
python3 test/refs.py "$android" "$t/main"
java -cp "$t/main:$t/test:$android" gen5w.ambient.AmbientTest
mkdir "$t/framework"
javac --release 8 -Xlint:-options -d "$t/framework" $(find test/framework -name '*.java') src/gen5w/ambient/DrivePulses.java
java -cp "$t/framework" gen5w.ambient.DrivePulsesTest
dalvik-exchange --dex --output="$t/ambient.jar" "$t/main"
python3 package.py pkg "$t/ambient.jar" dist

#!/usr/bin/env bash
# 在電腦上執行單元測試；加 --live 另外連線檢查資料來源。需要 JDK 與 org.json（自動下載到 build/）。
set -euo pipefail
cd "$(dirname "$0")"
JAR="${ANDROID_JAR:-/opt/android-sdk/android-34/android.jar}"
mkdir -p build/test
[ -f build/json.jar ] || curl -sSL -o build/json.jar https://repo1.maven.org/maven2/org/json/json/20240303/json-20240303.jar
javac -encoding UTF-8 -nowarn -cp build/json.jar:"$JAR" -d build/test src/com/soxl/calc/{Calc,Stats,Quotes,Http}.java test/com/soxl/calc/*.java 2>&1 | grep -v "^Note:" || true
java -Dstdout.encoding=UTF-8 -cp build/test:build/json.jar com.soxl.calc.CalcTest
if [ "${1:-}" = "--live" ]; then java -Dstdout.encoding=UTF-8 -cp build/test:build/json.jar com.soxl.calc.LiveDataCheck; fi

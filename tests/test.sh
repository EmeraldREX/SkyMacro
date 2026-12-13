#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/jp/local/skymacro/MapDetector.java app/src/main/java/jp/local/skymacro/GesturePlan.java tests/DetectorTest.java tests/GesturePlanTest.java
java -cp "$out" DetectorTest

java -cp "$out" GesturePlanTest

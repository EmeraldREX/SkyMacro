#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/jp/local/skymacro/MapDetector.java tests/DetectorTest.java
java -cp "$out" DetectorTest

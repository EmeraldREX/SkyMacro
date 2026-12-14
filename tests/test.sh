#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/jp/local/skymacro/MapDetector.java app/src/main/java/jp/local/skymacro/GesturePlan.java tests/DetectorTest.java app/src/main/java/jp/local/skymacro/MacroConfig.java tests/GesturePlanTest.java tests/MacroConfigTest.java app/src/main/java/jp/local/skymacro/TreasureFlow.java tests/TreasureFlowTest.java app/src/main/java/jp/local/skymacro/RewardDetector.java app/src/main/java/jp/local/skymacro/RewardFlow.java app/src/main/java/jp/local/skymacro/RouteCodec.java tests/RewardAndRouteTest.java app/src/main/java/jp/local/skymacro/TimingPolicy.java tests/TimingPolicyTest.java
java -cp "$out" DetectorTest

java -cp "$out" GesturePlanTest

java -cp "$out" MacroConfigTest

java -cp "$out" TreasureFlowTest

java -cp "$out" RewardAndRouteTest

java -cp "$out" TimingPolicyTest

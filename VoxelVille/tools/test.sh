#!/usr/bin/env bash
# Runs the plain-JVM logic tests (no Android device needed).
set -euo pipefail
cd "$(dirname "$0")/.."
out=build/test-classes
rm -rf "$out" && mkdir -p "$out"
D=src/com/voxelville/game
javac -d "$out" $D/Blocks.java $D/Noise.java $D/World.java $D/Player.java $D/Input.java $D/Game.java \
  $D/TimeRules.java test/com/voxelville/game/LogicTest.java
java -cp "$out" com.voxelville.game.LogicTest

#!/bin/sh
set -eu
ROOT="$(CDPATH='' cd -- "$(dirname -- "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT HUP INT TERM
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options -d "$TMP" \
    "$ROOT/src/ink/pengfei/douyin/ui/GlassPolicy.java" \
    "$ROOT/src/ink/pengfei/douyin/ui/GlasmioTokens.java" \
    "$ROOT/src/ink/pengfei/douyin/ui/DockGlassOptics.java" \
    "$ROOT/tools/DockGlassOpticsTest.java"
java -cp "$TMP" ink.pengfei.douyin.ui.DockGlassOpticsTest

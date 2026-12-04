#!/usr/bin/env bash
#
# Builds a self-contained Linux app image with jpackage and archives it.
# Usage: ./scripts/package.sh [version]
#
# Output: target/PvZ-Christmas-linux-x86_64.tar.gz
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

APP_NAME="PvZ-Christmas"
APP_VERSION="${1:-1.0.0}"
DIST_DIR="target/dist"
INPUT_DIR="target/package-input"
ARCHIVE="target/${APP_NAME}-linux-x86_64.tar.gz"

if ! command -v jpackage >/dev/null 2>&1; then
    echo "error: jpackage not found; install JDK 17 or newer" >&2
    exit 1
fi

echo "==> Building application jar"
./mvnw -q -DskipTests package
JAR="target/$(./mvnw -q help:evaluate -Dexpression=project.build.finalName -DforceStdout).jar"
if [[ ! -f "$JAR" ]]; then
    echo "error: application jar not found: $JAR" >&2
    exit 1
fi

# Ask Maven for the exact runtime jars instead of guessing versions.
./mvnw -q dependency:build-classpath \
    -Dmdep.outputFile=target/runtime-classpath.txt \
    -Dmdep.includeScope=runtime
CLASSPATH_FILE="target/runtime-classpath.txt"

GSON_JAR="$(tr ':' '\n' < "$CLASSPATH_FILE" | grep -E '/gson-[^/]*\.jar$' | head -n 1)"
JFX_MODULES="$(tr ':' '\n' < "$CLASSPATH_FILE" \
    | grep -E '/org/openjfx/.*-linux\.jar$' \
    | paste -sd: -)"

if [[ -z "$GSON_JAR" || ! -f "$GSON_JAR" ]]; then
    echo "error: Gson runtime jar not found" >&2
    exit 1
fi
if [[ -z "$JFX_MODULES" ]]; then
    echo "error: JavaFX Linux jars not found on the Maven classpath" >&2
    exit 1
fi

echo "==> Staging application files"
rm -rf "$DIST_DIR" "$INPUT_DIR" "$ARCHIVE"
mkdir -p "$INPUT_DIR"
cp "$JAR" "$INPUT_DIR/"
cp "$GSON_JAR" "$INPUT_DIR/"

echo "==> Creating app image with jpackage"
jpackage \
    --type app-image \
    --name "$APP_NAME" \
    --app-version "$APP_VERSION" \
    --vendor "PvZ OOP" \
    --description "Plants vs. Zombies - Christmas Edition" \
    --icon packaging/pvz-icon.png \
    --input "$INPUT_DIR" \
    --main-jar "$(basename "$JAR")" \
    --main-class com.pvz.Main \
    --module-path "$JFX_MODULES" \
    --add-modules javafx.controls,javafx.media \
    --dest "$DIST_DIR" \
    --java-options "-Dfile.encoding=UTF-8"

echo "==> Archiving"
tar -C "$DIST_DIR" -czf "$ARCHIVE" "$APP_NAME"

echo
echo "Package: $ARCHIVE"
echo "Run:     tar -xzf $ARCHIVE -C /tmp && /tmp/$APP_NAME/bin/$APP_NAME"

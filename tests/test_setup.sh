#!/bin/sh
# The setup page (setup/): its files read by the app's own code, and the app's backups through the page and back.
set -e
ROOT=$(cd "$(dirname "$0")/.." && pwd)
W=$(mktemp -d); trap 'rm -rf "$W"' EXIT
mkdir "$W/c" "$W/page" "$W/app"
javac -encoding UTF-8 -nowarn -d "$W/c" "$ROOT"/app/src/com/nemesis/kilowatch/core/*.java "$ROOT/tests/setup/SetupTest.java"
node "$ROOT/tests/setup/setup.js" make "$W/page"
java -Dfile.encoding=UTF-8 -cp "$W/c" SetupTest read "$W/page"
java -Dfile.encoding=UTF-8 -cp "$W/c" SetupTest make "$W/app"
node "$ROOT/tests/setup/setup.js" again "$W/app"
java -Dfile.encoding=UTF-8 -cp "$W/c" SetupTest compare "$W/app"

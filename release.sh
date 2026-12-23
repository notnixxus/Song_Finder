#!/bin/bash
# Publishes a new version for the in-app updater.
#   1. put the new version number into VERSION (e.g. 2.4)
#   2. ./release.sh "Deutsche Änderungen" "English changes"
#   3. git add -A && git commit -m "SongFinder <version>" && git push
set -e
ROOT=$(cd "$(dirname "$0")" && pwd)
cd "$ROOT"
[ -n "$1" ] || { echo "usage: ./release.sh \"Notizen (DE)\" \"Notes (EN)\""; exit 1; }
./build.sh
mkdir -p Download
cp dist/SongFinder.exe dist/SongFinder.apk Download/
python3 updater.py manifest VERSION Download/SongFinder.exe Download/SongFinder.apk "$1" "${2:-$1}" > Download/version.json
echo "Download/ updated to version $(cat VERSION):"
cat Download/version.json

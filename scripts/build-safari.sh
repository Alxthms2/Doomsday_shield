#!/usr/bin/env bash
# Builds a Safari (macOS + iOS) version of the Doomsday Shield extension.
# Requirements: a Mac with Xcode 15+, and an Apple Developer account ($99/yr) to ship on the App Store.
# Usage: ./scripts/build-safari.sh
set -euo pipefail
cd "$(dirname "$0")/.."
xcrun safari-web-extension-converter extension \
  --project-location safari \
  --app-name "Doomsday Shield" \
  --bundle-identifier com.doomsdayshield.safari \
  --swift --no-open --force
echo "Xcode project created in ./safari. Open it, pick your team under Signing, and run on an iPhone or Mac."

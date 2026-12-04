#!/usr/bin/env bash
# Usage: scripts/set-app-id.sh com.yourco.billsplitter
# Sets the store identity for Android + iOS in one go. Do this BEFORE the first upload: ids can never change after.
set -euo pipefail
ID="${1:?usage: set-app-id.sh <reverse.domain.id>}"
cd "$(dirname "$0")/.."
sed -i.bak "s/^APP_ID=.*/APP_ID=$ID/" gradle.properties
sed -i.bak "s/^BUNDLE_ID=.*/BUNDLE_ID=$ID/" iosApp/Config.xcconfig
sed -i.bak "s/com\.billsplitter\.app\"/$ID\"/g" fastlane/Appfile fastlane/Matchfile
find . -name '*.bak' -delete
echo "App id set to $ID (Kotlin package stays com.billsplitter.app on purpose — it is independent)."
echo "Also set the GitHub repo variable APP_ID=$ID"

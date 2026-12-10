#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROJECT="$ROOT_DIR/iosApp/iosApp.xcodeproj"
CONFIG="$ROOT_DIR/iosApp/Configuration/Config.xcconfig"
ARCHIVE="$ROOT_DIR/build/ios/Bazilo.xcarchive"
EXPORT="$ROOT_DIR/build/ios/export"
EXPORT_OPTIONS="$ROOT_DIR/scripts/ios-export-options.plist"

if ! JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null)"; then
    echo "JDK 21 is required to build the Kotlin framework." >&2
    exit 1
fi
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

read_config() {
    local key="$1"
    awk -F= -v key="$key" '$1 == key {sub(/^[^=]*=/, ""); gsub(/^[[:space:]]+|[[:space:]]+$/, ""); print; exit}' "$CONFIG"
}

MARKETING_VERSION="$(read_config MARKETING_VERSION)"
BUILD_NUMBER="$(read_config CURRENT_PROJECT_VERSION)"
if [[ -z "$MARKETING_VERSION" || -z "$BUILD_NUMBER" ]]; then
    echo "MARKETING_VERSION and CURRENT_PROJECT_VERSION must be set in $CONFIG" >&2
    exit 1
fi

printf 'Bazilo iOS version: %s (%s)\n' "$MARKETING_VERSION" "$BUILD_NUMBER"

SCHEME="$(xcodebuild -list -project "$PROJECT" | awk '/Schemes:/ {found=1; next} found && NF {gsub(/^[[:space:]]+|[[:space:]]+$/, ""); print; exit}')"
if [[ -z "$SCHEME" ]]; then
    echo "No shared Xcode scheme found in $PROJECT" >&2
    exit 1
fi
printf 'Using Xcode scheme: %s\n' "$SCHEME"

cd "$ROOT_DIR"
xcodebuild \
    -project "$PROJECT" \
    -scheme "$SCHEME" \
    -configuration Release \
    -destination 'generic/platform=iOS' \
    -archivePath "$ARCHIVE" \
    -allowProvisioningUpdates \
    archive

xcodebuild \
    -exportArchive \
    -archivePath "$ARCHIVE" \
    -exportOptionsPlist "$EXPORT_OPTIONS" \
    -exportPath "$EXPORT" \
    -allowProvisioningUpdates

printf 'Uploaded Bazilo %s (%s) to App Store Connect.\n' "$MARKETING_VERSION" "$BUILD_NUMBER"

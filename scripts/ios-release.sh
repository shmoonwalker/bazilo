#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROJECT="$ROOT_DIR/iosApp/iosApp.xcodeproj"
CONFIG="$ROOT_DIR/iosApp/Configuration/Config.xcconfig"
ARCHIVE="$ROOT_DIR/build/ios/Bazilo.xcarchive"
EXPORT="$ROOT_DIR/build/ios/export"
EXPORT_OPTIONS="$ROOT_DIR/scripts/ios-export-options.plist"

if [[ -z "${JAVA_HOME:-}" ]] || [[ ! -x "$JAVA_HOME/bin/java" ]] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -Eq '"21([.]|")'; then
    if ! JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null)"; then
        echo "JDK 21 is required to build the Kotlin framework." >&2
        exit 1
    fi
fi
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

if [[ -n "${ASC_KEY_ID:-}" || -n "${ASC_ISSUER_ID:-}" || -n "${ASC_KEY_PATH:-}" ]]; then
    if [[ -z "${ASC_KEY_ID:-}" || -z "${ASC_ISSUER_ID:-}" || -z "${ASC_KEY_PATH:-}" ]]; then
        echo "ASC_KEY_ID, ASC_ISSUER_ID and ASC_KEY_PATH must all be set together." >&2
        exit 1
    fi
    if [[ ! -r "$ASC_KEY_PATH" ]]; then
        echo "ASC_KEY_PATH is not a readable file." >&2
        exit 1
    fi
fi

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

FRAMEWORK_LOG="$(mktemp)"
trap 'rm -f "$FRAMEWORK_LOG"' EXIT
if ! ./gradlew --console=plain :composeApp:linkReleaseFrameworkIosArm64 2>&1 | tee "$FRAMEWORK_LOG"; then
    echo "Kotlin iOS framework build failed; refusing to archive." >&2
    exit 1
fi
if grep -Fq ':composeApp:linkReleaseFrameworkIosArm64 SKIPPED' "$FRAMEWORK_LOG"; then
    echo "Kotlin iOS framework task was skipped; refusing to archive or upload." >&2
    exit 1
fi

run_xcodebuild() {
    if [[ -n "${ASC_KEY_ID:-}" ]]; then
        xcodebuild "$@" \
            -allowProvisioningUpdates \
            -authenticationKeyPath "$ASC_KEY_PATH" \
            -authenticationKeyID "$ASC_KEY_ID" \
            -authenticationKeyIssuerID "$ASC_ISSUER_ID"
    else
        xcodebuild "$@" -allowProvisioningUpdates
    fi
}

run_xcodebuild \
    -project "$PROJECT" \
    -scheme "$SCHEME" \
    -configuration Release \
    -destination 'generic/platform=iOS' \
    -archivePath "$ARCHIVE" \
    archive

run_xcodebuild \
    -exportArchive \
    -archivePath "$ARCHIVE" \
    -exportOptionsPlist "$EXPORT_OPTIONS" \
    -exportPath "$EXPORT"

printf 'Uploaded Bazilo %s (%s) to App Store Connect.\n' "$MARKETING_VERSION" "$BUILD_NUMBER"

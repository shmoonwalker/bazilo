#!/usr/bin/env bash
# Host verification only. Does not read or modify any application Gradle project.
set -euo pipefail
cd "$(dirname "$0")"
if [[ -z "${KOTLIN_HOME:-}" ]]; then
  echo 'Set KOTLIN_HOME to the unpacked Kotlin CLI distribution (see README.md).' >&2
  exit 2
fi
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cache=${BAZILO_TEST_CACHE:-${XDG_CACHE_HOME:-$HOME/.cache}/bazilo-game-lab}
mkdir -p "$cache"
serialization=1.13.0
verify() {
  if command -v sha256sum >/dev/null; then
    printf '%s  %s\n' "$2" "$1" | sha256sum -c - >/dev/null
  else
    printf '%s  %s\n' "$2" "$1" | shasum -a 256 -c - >/dev/null
  fi
}
runtime() {
  local module="kotlinx-serialization-$1-jvm"
  local file="$module-$serialization.jar"
  if [[ ! -f "$cache/$file" ]] || ! verify "$cache/$file" "$2"; then
    curl --fail --silent --show-error --location \
      "https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/$module/$serialization/$file" -o "$work/$file" || return 1
    verify "$work/$file" "$2" || return 1
    cp "$work/$file" "$cache/$file" || return 1
  fi
  printf '%s' "$cache/$file"
}
core=$(runtime core db2eb98f585a408970ce726af9dfbaccbdfe5df498ccd9dba9918d208974302d)
json=$(runtime json 389b0dd9b4b952db889c160a2478b1cbe54680804f5315756108389dbe9df251)
deps="$core:$json"
for game in only-if-i-say code-crackers horse-race maexchen hidden-treasure guess-me word-categories ridiculous-court broken-picture last-pebble twin-spot; do
  # A separate compiler invocation catches accidental cross-game imports.
  "$KOTLIN_HOME/bin/kotlinc" "$game"/src/*.kt "$game"/test/*.kt -cp "$deps" \
    -Xplugin="$KOTLIN_HOME/lib/kotlinx-serialization-compiler-plugin.jar" -d "$work/$game.jar"
  "$KOTLIN_HOME/bin/kotlinr" -classpath "$work/$game.jar:$deps" "app.bazilo.games.${game//-/}.TestsKt"
  printf 'PASS %s\n' "$game"
done

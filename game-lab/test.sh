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
verify() {
  if command -v sha256sum >/dev/null; then
    printf '%s  %s\n' "$2" "$1" | sha256sum -c - >/dev/null
  else
    printf '%s  %s\n' "$2" "$1" | shasum -a 256 -c - >/dev/null
  fi
}
runtime() {
  local module="kotlinx-serialization-$1-jvm"
  local file="$module-1.9.0.jar"
  if [[ ! -f "$cache/$file" ]] || ! verify "$cache/$file" "$2"; then
    curl --fail --silent --show-error --location \
      "https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/$module/1.9.0/$file" -o "$work/$file" || return 1
    verify "$work/$file" "$2" || return 1
    cp "$work/$file" "$cache/$file" || return 1
  fi
  printf '%s' "$cache/$file"
}
core=$(runtime core 1f0afa172110e45a7231ef1b44ae8fd84c1ebaff96f3fc3ad68ef8c48120b59c)
json=$(runtime json d94cc34cae39246a1af74fda63f9c4812ce12216ef641d5fa3bbbb539a6922d8)
deps="$core:$json"
for game in bussen outsider pantomime time-bomb; do
  # A separate compiler invocation catches accidental cross-game imports.
  "$KOTLIN_HOME/bin/kotlinc" "$game"/src/*.kt "$game"/test/*.kt -cp "$deps" \
    -Xplugin="$KOTLIN_HOME/lib/kotlinx-serialization-compiler-plugin.jar" -d "$work/$game.jar"
  "$KOTLIN_HOME/bin/kotlin" -classpath "$work/$game.jar:$deps" "app.bazilo.games.${game//-/}.TestsKt"
  printf 'PASS %s\n' "$game"
done

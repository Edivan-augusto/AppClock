#!/usr/bin/env sh
# Minimal launcher; the wrapper JAR will be resolved by Android Studio.
DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
exec "${DIR}/gradlew" "$@"

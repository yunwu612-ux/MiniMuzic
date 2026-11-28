#!/usr/bin/env sh
if command -v gradle >/dev/null 2>&1; then exec gradle "$@"; fi
echo "Install Gradle 8.7 or open this project in Android Studio." >&2
exit 1

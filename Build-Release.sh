#!/usr/bin/env bash
set -euo pipefail

if [[ "${ALLOW_UNSIGNED_RELEASE:-0}" != "1" ]]; then
  missing=()
  for var in ANDROID_KEYSTORE_PATH ANDROID_KEYSTORE_PASSWORD ANDROID_KEY_ALIAS ANDROID_KEY_PASSWORD; do
    if [[ -z "${!var:-}" ]]; then
      missing+=("$var")
    fi
  done
  if (( ${#missing[@]} > 0 )); then
    echo "ERROR: Missing release signing environment variable(s): ${missing[*]}" >&2
    echo "Set ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD" >&2
    echo "or run with ALLOW_UNSIGNED_RELEASE=1 to intentionally produce an unsigned release APK." >&2
    exit 1
  fi
  if [[ ! -f "${ANDROID_KEYSTORE_PATH}" ]]; then
    echo "ERROR: Keystore file not found at ANDROID_KEYSTORE_PATH=${ANDROID_KEYSTORE_PATH}" >&2
    exit 1
  fi
fi

./gradlew lintRelease assembleRelease

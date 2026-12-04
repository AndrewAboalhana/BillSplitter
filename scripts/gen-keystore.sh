#!/usr/bin/env bash
# Creates the Android upload keystore ONCE. Back it up (password manager + offline). Losing it = painful Play recovery.
set -euo pipefail
OUT="${1:-upload-keystore.jks}"
keytool -genkeypair -v -keystore "$OUT" -alias upload -keyalg RSA -keysize 2048 -validity 10000
echo
echo "GitHub secrets to set:"
echo "  ANDROID_KEYSTORE_BASE64 = $(base64 -w0 "$OUT" 2>/dev/null || base64 "$OUT" | tr -d '\n') (truncated here; run: base64 -w0 $OUT)"
echo "  ANDROID_KEY_ALIAS = upload   ANDROID_KEYSTORE_PASSWORD / ANDROID_KEY_PASSWORD = what you typed"
echo "Enroll in Play App Signing when creating the app (default) so this is only the UPLOAD key."

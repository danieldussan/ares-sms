#!/usr/bin/env bash
# Creates the release key once, outside the repo, and uploads it as GitHub Actions secrets.
# Losing the key means every phone has to uninstall the app before the next update: back it up.
set -euo pipefail
dir="${ARES_KEY_DIR:-$HOME/.config/ares-sms}"
keystore="$dir/release.jks"
password="$dir/release.password"

if [ ! -f "$keystore" ]; then
  umask 077
  mkdir -p "$dir"
  head -c 32 /dev/urandom | base64 | tr -d '\n=+/' > "$password"
  keytool -genkeypair -keystore "$keystore" -storetype PKCS12 -storepass:file "$password" \
    -alias ares-sms -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Ares SMS"
  echo "New key in $dir"
fi

if [ "${1:-}" != "--local" ]; then
  base64 -w0 "$keystore" | gh secret set ARES_KEYSTORE_BASE64
  gh secret set ARES_KEYSTORE_PASSWORD < "$password"
  echo "Secrets uploaded"
fi

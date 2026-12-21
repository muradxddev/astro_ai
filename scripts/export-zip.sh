#!/usr/bin/env bash
set -euo pipefail

OUTPUT_ZIP="${1:-astro-ai-android-source.zip}"

rm -f "$OUTPUT_ZIP"
zip -r "$OUTPUT_ZIP" . \
  -x ".git/*" \
  -x ".gradle/*" \
  -x ".kotlin/*" \
  -x "build/*" \
  -x "app/build/*" \
  -x ".build-outputs/*" \
  -x ".android-preview/*" \
  -x ".env" \
  -x "local.properties" \
  -x "debug.keystore" \
  -x "debug.keystore.base64" \
  -x "*-debug.log" \
  -x "*.zip"

echo "Created clean source archive: $OUTPUT_ZIP"

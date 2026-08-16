#!/usr/bin/env bash
set -euo pipefail

if ! command -v gradle >/dev/null 2>&1; then
  echo "Gradle is not installed. See README.md > Development setup." >&2
  exit 1
fi

gradle -p core clean test build
gradle -p platforms/forge-1.20.1 clean build
gradle -p platforms/neoforge-1.21.1 clean build
gradle -p platforms/neoforge-26.1.2 clean build

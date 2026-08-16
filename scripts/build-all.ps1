$ErrorActionPreference = "Stop"

if (-not (Get-Command gradle -ErrorAction SilentlyContinue)) {
    throw "Gradle is not installed. See README.md > Development setup."
}

gradle -p core clean test build
gradle -p platforms/forge-1.20.1 clean build
gradle -p platforms/neoforge-1.21.1 clean build
gradle -p platforms/neoforge-26.1.2 clean build

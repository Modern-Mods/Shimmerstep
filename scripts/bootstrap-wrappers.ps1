$ErrorActionPreference = "Stop"

if (-not (Get-Command gradle -ErrorAction SilentlyContinue)) {
    throw "A system Gradle installation is required once to generate the project wrappers."
}

gradle -p core wrapper --gradle-version 8.8
gradle -p platforms/forge-1.20.1 wrapper --gradle-version 8.8
gradle -p platforms/neoforge-1.21.1 wrapper --gradle-version 9.2.1
gradle -p platforms/neoforge-26.1.2 wrapper --gradle-version 9.2.1

Write-Host "Generated independent Gradle wrappers for all four builds. Commit the wrapper files afterward."

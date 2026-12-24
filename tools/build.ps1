# For programmers only: builds the three apps, runs the tests and updates the "apks" folder.
# Needs JDK 17 (JAVA_HOME) and Android SDK 34 (ANDROID_HOME). All three must come from the same PC: the timer and the
# calendar only accept apps with the same signature.
$ErrorActionPreference = 'Stop'
if (-not $env:JAVA_HOME -or -not $env:ANDROID_HOME) { throw 'Set JAVA_HOME (JDK 17) and ANDROID_HOME (Android SDK 34). To only install, use INSTALL.cmd.' }
$root = Split-Path $PSScriptRoot
foreach ($a in 'weather', 'launcher', 'assistant') {
    Write-Host "Building $a..."
    Push-Location (Join-Path $root $a)
    try { & .\gradlew.bat --no-daemon --console=plain testReleaseUnitTest assembleRelease } finally { Pop-Location }
    if ($LASTEXITCODE) { throw "Building $a failed." }
    Copy-Item -Force (Join-Path $root "$a\app\build\outputs\apk\release\app-release.apk") (Join-Path $root "apks\$a.apk")
}

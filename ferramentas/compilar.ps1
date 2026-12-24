# Só para quem programa: compila os três apps, roda os testes e atualiza a pasta "prontos".
# Precisa do JDK 17 (JAVA_HOME) e do Android SDK 34 (ANDROID_HOME). Os três têm de sair do mesmo PC: o timer e a
# agenda só aceitam apps com a mesma assinatura.
$ErrorActionPreference = 'Stop'
if (-not $env:JAVA_HOME -or -not $env:ANDROID_HOME) { throw 'Defina JAVA_HOME (JDK 17) e ANDROID_HOME (Android SDK 34). Para só instalar, use o INSTALAR.cmd.' }
$raiz = Split-Path $PSScriptRoot
foreach ($a in 'clima', 'launcher', 'agente') {
    Write-Host "Compilando $a..."
    Push-Location (Join-Path $raiz $a)
    try { & .\gradlew.bat --no-daemon --console=plain testReleaseUnitTest assembleRelease } finally { Pop-Location }
    if ($LASTEXITCODE) { throw "A compilação de $a falhou." }
    Copy-Item -Force (Join-Path $raiz "$a\app\build\outputs\apk\release\app-release.apk") (Join-Path $raiz "prontos\$a.apk")
}

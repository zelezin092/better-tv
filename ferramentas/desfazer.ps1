# Devolve a TV ao que era antes do INSTALAR.
param([string]$Adb, [switch]$Ingles)
. (Join-Path $PSScriptRoot 'comum.ps1')
Rodar {
    Write-Host ''
    Diz 'Vou tirar a tela inicial nova, o clima e o assistente, e devolver a tela e o assistente de antes.'
    Diz 'A chave, os bilhetes e os ajustes desses apps também saem da TV. Seus outros apps não mudam.'
    if (-not (Sim 'Continuar?')) { Parar 'Nada foi mudado.' }
    Preparar-Adb $Adb
    Conectar
    Titulo 'Desfazer'
    $antes = if (Test-Path (Arquivo-Antes)) { Get-Content -Raw -Encoding UTF8 (Arquivo-Antes) | ConvertFrom-Json }
    $nossos = "^($([regex]::Escape($LAUNCHER))|$([regex]::Escape($AGENTE))|$([regex]::Escape($CLIMA)))/"

    # Os outros ajudantes de acessibilidade continuam ligados.
    $resto = ((Tv 'settings get secure enabled_accessibility_services') -split ':' | Where-Object { $_ -and $_ -ne 'null' -and $_ -notmatch $nossos }) -join ':'
    if ($resto) { Tv "settings put secure enabled_accessibility_services '$resto'" | Out-Null } else { Tv 'settings delete secure enabled_accessibility_services; settings put secure accessibility_enabled 0' | Out-Null }

    $dono = if ($antes -and $antes.assistente -match '/' -and $antes.assistente -notmatch $nossos) { ($antes.assistente -split '/')[0] } else { 'com.google.android.katniss' }
    if ((Tv 'settings get secure assistant') -like "$AGENTE/*") { Tv "cmd role add-role-holder --user 0 android.app.role.ASSISTANT $dono" | Out-Null }

    if ((Tv 'settings get secure screensaver_components') -match $nossos) {
        if ($antes -and $antes.protecao -match '/' -and $antes.protecao -notmatch $nossos) { Tv "settings put secure screensaver_components '$($antes.protecao)'" | Out-Null }
        else { Tv 'settings delete secure screensaver_components' | Out-Null }
    }

    # A tela de antes volta primeiro: sem ela, não tiro a nova.
    $inicio = if ($antes -and $antes.inicio -match '/' -and $antes.inicio -notmatch $nossos) { $antes.inicio } else { '' }
    if ($inicio) { Tv "cmd package set-home-activity --user 0 $inicio" | Out-Null }
    $outras = (Tv 'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME') -split "`n" | ForEach-Object { $_.Trim() } |
        Where-Object { $_ -match '^[\w.]+/\S+$' -and $_ -notmatch $nossos -and $_ -notmatch 'FallbackHome' }
    if (-not $outras) { Parar 'A tela original desta TV está desativada. Para a TV não ficar sem tela inicial, não tirei a nova. O assistente anterior já voltou.' }

    $nomes = @{ $AGENTE = 'Assistente de voz'; $CLIMA = 'Clima'; $LAUNCHER = 'Tela inicial nova' }
    foreach ($p in $AGENTE, $CLIMA, $LAUNCHER) {
        if ((Tv "pm path $p") -notmatch 'package:') { continue }
        if ((Adb -s $script:tv uninstall $p) -match 'Success') { Certo 'Saiu: {0}' (T $nomes[$p]) } else { Aviso 'Não consegui tirar: {0}. Tire na TV: Configurações > Apps.' (T $nomes[$p]) }
    }
    Tv 'input keyevent HOME' | Out-Null
    Certo 'A TV voltou à tela de antes.'
    Remove-Item -ErrorAction SilentlyContinue (Arquivo-Antes)
    Fechar-Porta
}

# Puts the TV back as it was before INSTALL.
param([string]$Adb, [switch]$Portuguese)
. (Join-Path $PSScriptRoot 'common.ps1')
Run-Steps {
    Write-Host ''
    Say 'This removes the new home screen, the weather and the assistant, and brings back the previous screen and assistant.'
    Say 'These apps'' key, notes and settings leave the TV too. Your other apps do not change.'
    if (-not (Yes 'Go on?')) { Stop-Here 'Nothing was changed.' }
    Prepare-Adb $Adb
    Connect-Tv
    Title 'Undo'
    $before = if (Test-Path (Before-File)) { Get-Content -Raw -Encoding UTF8 (Before-File) | ConvertFrom-Json }
    $ours = "^($([regex]::Escape($LAUNCHER))|$([regex]::Escape($ASSISTANT))|$([regex]::Escape($WEATHER)))/"

    # The other accessibility helpers stay on.
    $rest = ((Tv 'settings get secure enabled_accessibility_services') -split ':' | Where-Object { $_ -and $_ -ne 'null' -and $_ -notmatch $ours }) -join ':'
    if ($rest) { Tv "settings put secure enabled_accessibility_services '$rest'" | Out-Null } else { Tv 'settings delete secure enabled_accessibility_services; settings put secure accessibility_enabled 0' | Out-Null }

    $owner = if ($before -and $before.assistant -match '/' -and $before.assistant -notmatch $ours) { ($before.assistant -split '/')[0] } else { 'com.google.android.katniss' }
    if ((Tv 'settings get secure assistant') -like "$ASSISTANT/*") { Tv "cmd role add-role-holder --user 0 android.app.role.ASSISTANT $owner" | Out-Null }

    if ((Tv 'settings get secure screensaver_components') -match $ours) {
        if ($before -and $before.screensaver -match '/' -and $before.screensaver -notmatch $ours) { Tv "settings put secure screensaver_components '$($before.screensaver)'" | Out-Null }
        else { Tv 'settings delete secure screensaver_components' | Out-Null }
    }

    # The previous screen comes back first: without it, the new one is not removed.
    $homeScreen = if ($before -and $before.homeScreen -match '/' -and $before.homeScreen -notmatch $ours) { $before.homeScreen } else { '' }
    if ($homeScreen) { Tv "cmd package set-home-activity --user 0 $homeScreen" | Out-Null }
    $others = (Tv 'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME') -split "`n" | ForEach-Object { $_.Trim() } |
        Where-Object { $_ -match '^[\w.]+/\S+$' -and $_ -notmatch $ours -and $_ -notmatch 'FallbackHome' }
    if (-not $others) { Stop-Here 'This TV''s original screen is disabled. So that the TV is not left without a home screen, the new one was kept. The previous assistant is back.' }

    $names = @{ $ASSISTANT = 'Voice assistant'; $WEATHER = 'Weather'; $LAUNCHER = 'New home screen' }
    foreach ($p in $ASSISTANT, $WEATHER, $LAUNCHER) {
        if ((Tv "pm path $p") -notmatch 'package:') { continue }
        if ((Adb -s $script:tv uninstall $p) -match 'Success') { Ok 'Removed: {0}' (T $names[$p]) } else { Warn 'Could not remove: {0}. Remove it on the TV: Settings > Apps.' (T $names[$p]) }
    }
    Tv 'input keyevent HOME' | Out-Null
    Ok 'The TV is back to its previous screen.'
    Remove-Item -ErrorAction SilentlyContinue (Before-File)
    Close-Port
}

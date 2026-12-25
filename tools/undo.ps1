# Puts the TV back as it was before INSTALL.
param([string]$Adb, [string]$Language)
. (Join-Path $PSScriptRoot 'common.ps1')
Run-Steps {
    Write-Host ''
    Say 'This removes the new home screen, the weather and the assistant, and brings back the previous screen and assistant.'
    Say 'The key, the notes, the photos you sent and the settings of these apps leave the TV too. Your other apps do not change.'
    if (-not (Yes 'Go on?')) { Stop-Here 'Nothing was changed.' }
    Prepare-Adb $Adb
    Connect-Tv
    Title 'Undo'
    # First of all the person's photos, even if the home screen has to stay; and one that was left on its way (photos.ps1).
    Tv "content delete --uri content://$LAUNCHER.theme/photos; rm -rf /data/local/tmp/better-tv" | Out-Null
    $name = "^[^\s']+/[^\s']+`$"   # what the copy from before must look like to be written on the TV
    $before = if (Test-Path -LiteralPath (Before-File)) { Get-Content -Raw -Encoding UTF8 -LiteralPath (Before-File) | ConvertFrom-Json }
    $ours = "^($([regex]::Escape($LAUNCHER))|$([regex]::Escape($ASSISTANT))|$([regex]::Escape($WEATHER)))/"

    # The other accessibility helpers stay on.
    $rest = ((Setting 'enabled_accessibility_services') -split ':' | Where-Object { $_ -and $_ -ne 'null' -and $_ -notmatch $ours }) -join ':'
    if ($rest) { Tv "settings put secure enabled_accessibility_services '$rest'" | Out-Null } else { Tv 'settings delete secure enabled_accessibility_services; settings put secure accessibility_enabled 0' | Out-Null }

    $owner = if ($before -and $before.assistant -match $name -and $before.assistant -notmatch $ours) { ($before.assistant -split '/')[0] } else { 'com.google.android.katniss' }
    if ((Setting 'assistant') -like "$ASSISTANT/*") { Tv "cmd role add-role-holder --user 0 android.app.role.ASSISTANT $owner" | Out-Null }

    if ((Setting 'screensaver_components') -match $ours) {
        if ($before -and $before.screensaver -match $name -and $before.screensaver -notmatch $ours) { Tv "settings put secure screensaver_components '$($before.screensaver)'" | Out-Null }
        else { Tv 'settings delete secure screensaver_components' | Out-Null }
    }

    # The previous screen comes back first: without it, the new one is not removed.
    $homeScreen = if ($before -and $before.homeScreen -match $name -and $before.homeScreen -notmatch $ours) { $before.homeScreen } else { '' }
    if ($homeScreen) { Tv "cmd package set-home-activity --user 0 $homeScreen" | Out-Null }
    $screens = Tv 'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME'
    if (-not $screens) { Stop-Lost }
    $others = $screens -split "`n" | ForEach-Object { $_.Trim() } |
        Where-Object { $_ -match '^[\w.]+/\S+$' -and $_ -notmatch $ours -and $_ -notmatch 'FallbackHome' }
    if (-not $others) { Stop-Here 'This TV''s original screen is disabled. So that the TV is not left without a home screen, the new one was kept. The previous assistant is back.' }

    $names = @{ $ASSISTANT = 'Voice assistant'; $WEATHER = 'Weather'; $LAUNCHER = 'New home screen' }
    $all = $true
    foreach ($p in $ASSISTANT, $WEATHER, $LAUNCHER) {
        if ((Installed $p) -eq 'no') { continue }
        # The screensaver is the launcher's: removing it while it is on ends it, and then Android puts the TV to sleep and the connection is gone.
        if ($p -eq $LAUNCHER) { Tv 'input keyevent WAKEUP' | Out-Null }
        if ((Adb -s $script:tv uninstall $p) -match 'Success') { Ok 'Removed: {0}' (T $names[$p]) } else { $all = $false; Warn 'Could not remove: {0}. Remove it on the TV: Settings > Apps.' (T $names[$p]) }
    }
    Tv 'input keyevent HOME' | Out-Null
    Ok 'The TV is back to its previous screen.'
    if ($all) { Remove-Item -ErrorAction SilentlyContinue -LiteralPath (Before-File), (Theme-File) }
    Close-Port
}

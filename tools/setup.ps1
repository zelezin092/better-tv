# Installs everything on the TV, asking questions. Opened by INSTALL.cmd; with -KeyOnly, by CHANGE-KEY.cmd.
param([switch]$KeyOnly, [string]$Adb, [string]$Language)
. (Join-Path $PSScriptRoot 'common.ps1')

function Save-Before {
    $file = Before-File
    if (Test-Path -LiteralPath $file) { return }   # the first copy is the one that counts
    @{ homeScreen = Current-Home; assistant = Setting 'assistant'; accessibility = Setting 'enabled_accessibility_services'
       screensaver = Setting 'screensaver_components' } | ConvertTo-Json | Set-Content -Encoding UTF8 -LiteralPath $file
}

function Install-Apps {
    Title 'Install the apps'
    $names = @{ weather = 'Weather'; launcher = 'Home screen'; assistant = 'Voice assistant' }
    foreach ($a in $script:apps) {
        # What is missing from last time goes before the launcher, whose installation then makes it start again and find everything.
        if ($a -eq 'launcher' -and -not $script:isNew -and (Test-Path -PathType Leaf -LiteralPath (Theme-File))) { Send-Theme }
        # The screensaver is the launcher's: installing while it is on ends it, and then Android puts the TV to sleep and the connection is gone.
        if ($a -eq 'launcher') { Tv 'input keyevent WAKEUP' | Out-Null }
        $extra = @(if ($a -eq 'assistant' -and $script:sdk -ge 30) { '--force-queryable' })   # without it the remote's buttons cannot see the app; the outer @() keeps it from being split into letters
        $r = Adb -s $script:tv install -r @extra (Join-Path $root "apks\$a.apk")
        if ($r -match 'Success') {
            Ok $names[$a]
            # At once, and only on a new TV: if the assistant fails below, the next time the launcher is no longer new. On a TV that already has it, this would erase the person's settings.
            if ($a -eq 'launcher' -and $script:isNew) { Send-Theme }
            continue
        }
        if ($r -match 'UPDATE_INCOMPATIBLE') { Stop-Here 'The TV already has another version of the {0} app, made by someone else. Run UNDO, then INSTALL.' (T $names[$a]) }
        if ($r -match 'VERIFICATION') { Stop-Here 'The TV''s protection stopped the {0} app. If the TV shows a message, answer it; then open INSTALL again.' (T $names[$a]) }
        if ($r -match 'INSUFFICIENT_STORAGE') { Stop-Here 'The TV is out of space. Uninstall an app you do not use and try again.' }
        # What adb says at the end of a line when the connection is gone, or nothing where the answer should be. A refusal by the TV itself comes as "Failure [...]".
        # "Performing Streamed Install" says nothing, and may come after the error.
        $last = "$($r -split "`n" | ForEach-Object { $_.Trim() } | Where-Object { $_ -and $_ -cnotmatch '^Performing .*Install$' } | Select-Object -Last 1)"
        if ($r -notmatch 'Failure \[' -and ($r -match "(?m)(device '[^']*' not found|device offline|: closed)\.?\s*$" -or $last -match '^$|\.apk:$')) { Stop-Lost }
        Stop-Here 'The TV refused the {0} app. Show this line to whoever helps you: {1}' (T $names[$a]) $last
    }
}

# config.json makes the launcher forget what the person chose in its settings; the pictures do not. So, on a launcher that is not new, it only goes if the person agrees.
function Send-Theme {
    $uri = "content://$LAUNCHER.theme"
    $arrived = @(Get-Content -LiteralPath (Theme-File))
    $plain = $arrived -contains 'no config.json'   # the person did not want it: the pictures are there, but none is shown until it is chosen
    $files = @('config.json') + (Get-ChildItem -LiteralPath (Join-Path $root 'theme\wallpapers') -File | ForEach-Object { "wallpapers/$($_.Name)" })
    foreach ($f in $files) {
        if ($arrived -contains $f -or ($plain -and $f -eq 'config.json')) { continue }
        $line = $f
        $good = $f -eq 'config.json' -and -not $script:isNew -and -not (Yes 'The look of the home screen may not have arrived last time. Sending it now undoes what was changed in "Launcher settings". Send it?')
        if ($good) { $plain = $true; $line = 'no config.json' }
        for ($i = 0; $i -lt 2 -and -not $good; $i++) {   # the connection may drop on the way: the file goes again, from the start
            if ((Adb -s $script:tv push (Join-Path $root "theme\$f") /data/local/tmp/theme.tmp) -match '1 file pushed') {
                $r = Try-Tv "content write --uri $uri/$f < /data/local/tmp/theme.tmp; rm -f /data/local/tmp/theme.tmp"
                $good = $null -ne $r -and $r -notmatch 'Error|Exception|No such file'
            } else { $r = Try-Tv 'true' }
            if ($null -eq $r) { break }
        }
        if (-not $good) { Warn 'The wallpapers could not be copied. Everything else works.'; Say '  Open INSTALL again later: it sends what is missing.'; return }
        try { Add-Content -Force -LiteralPath (Theme-File) $line } catch { }   # not written down, it only goes again next time
    }
    Remove-Item -Force -ErrorAction SilentlyContinue -LiteralPath (Theme-File)
    if ($script:isNew) { Tv "am force-stop $LAUNCHER" | Out-Null }   # later it would turn its accessibility off
    if ($plain) { Ok 'Wallpapers copied. To see one, choose it in "Launcher settings".' } else { Ok 'Wallpapers.' }
}

# Fire TV does not let the home screen be changed. What can be done is open the new one right after Amazon's appears.
function Enable-FireHome {
    Say 'A Fire TV always opens Amazon''s screen with the Home button. "Accessibility" can open the new screen right after it.'
    Say 'It is also used for the timers and the button jobs. This stays on the TV: the launcher has no internet access.'
    if (-not (Yes 'Turn it on?')) { Warn 'Left off. Open the new screen from the list of apps, where it is called "Home".'; return }
    Enable-Accessibility $HOMEKEY, $BUTTONS
    Tv "am start -n $LAUNCHER/.MainActivity" | Out-Null
    Write-Host ''
    Say 'Now try the remote: open any app and press the Home button (the little house).'
    if (Yes 'Did the new screen come up, even if Amazon''s flashed first?') { Ok 'New home screen. An Amazon update may turn this off; if so, open INSTALL again.' }
    else { Warn 'This Fire TV did not allow it. Open the new screen from the list of apps, where it is called "Home". Everything else works.' }
}

function Enable-Accessibility([string[]]$services) {
    $list = Setting 'enabled_accessibility_services'
    if ($list -eq 'null') { $list = '' }
    $list = (@($list -split ':') + $services | Where-Object { $_ } | Select-Object -Unique) -join ':'
    Tv "settings put secure enabled_accessibility_services '$list'; settings put secure accessibility_enabled 1" | Out-Null
    Start-Sleep -Seconds 2
}

function Enable-Home {
    Tv "cmd package set-home-activity --user 0 $LAUNCHER/.MainActivity" | Out-Null
    Tv 'input keyevent HOME' | Out-Null
    if ((Current-Home) -like "$LAUNCHER/*") { Ok 'New home screen.' }
    else {
        Warn 'The TV did not allow the home screen to be changed from here. Press the Home button (the little house) on the remote.'
        Say '  If it asks, choose "Home" and then "Always". If it does not ask, this TV only accepts its own screen:'
        Say '  you can still open the new one from the list of apps, where it is called "Home".'
    }
}

function Enable-Buttons {
    Write-Host ''
    Say 'The timers and the button jobs use the TV''s "Accessibility". With it, the launcher receives the remote''s'
    Say 'key presses and notices which app opened. This stays on the TV: the launcher has no internet access.'
    if (-not (Yes 'Turn it on?')) { Warn 'Left off. You can turn it on later by opening INSTALL again.'; return }
    Enable-Accessibility $BUTTONS
    if ((Setting 'enabled_accessibility_services') -like "*$BUTTONS*") { Ok 'Buttons and timers.' }
    else { Warn 'The TV did not allow it. Turn it on there: Settings > System > Accessibility > "Remote buttons".' }
}

# The id the assistant knows, the name, the page where the key is created, how the key starts and what it costs.
$COMPANIES = @(
    @('gemini', 'Gemini, by Google', 'https://aistudio.google.com/apikey', '(AIza|AQ\.)', 'free, with limits'),
    @('nvidia', 'NVIDIA', 'https://build.nvidia.com/settings/api-keys', 'nvapi-', 'free, with limits'),
    @('groq', 'Groq', 'https://console.groq.com/keys', 'gsk_', 'free, with limits'),
    @('openrouter', 'OpenRouter', 'https://openrouter.ai/settings/keys', 'sk-or-', 'free, with limits'),
    @('cerebras', 'Cerebras', 'https://cloud.cerebras.ai', 'csk-', 'paid'),
    @('mistral', 'Mistral', 'https://console.mistral.ai/api-keys', '', 'paid'),
    @('openai', 'OpenAI', 'https://platform.openai.com/api-keys', 'sk-(?!or-|ant-)', 'paid'),
    @('deepseek', 'DeepSeek', 'https://platform.deepseek.com/api_keys', 'sk-(?!or-|ant-|proj-)', 'paid'),
    @('xai', 'xAI', 'https://console.x.ai', 'xai-', 'paid')
)

function Send-Key {
    Title 'Voice assistant key'
    Say 'The key is a password that lets the assistant use one company''s artificial intelligence. Some are free.'
    Say 'With the free ones, do not add a card or turn billing on. Volume, opening apps, timers and notes work without the key.'
    if (-not (Yes 'Add the key now?')) { Warn 'No problem: open CHANGE-KEY whenever you like.'; return }
    Write-Host ''
    Say 'Which company? If in doubt, choose 1.'
    for ($i = 0; $i -lt $COMPANIES.Count; $i++) { Write-Host "  $($i + 1) = $(T $COMPANIES[$i][1]) ($(T $COMPANIES[$i][4]))" }
    do { $choice = Ask 'Type the number of the company' } until ($choice -match '^[1-9]$')
    $id, $name, $site, $prefix, $cost = $COMPANIES[[int]$choice - 1]
    if ($cost -eq 'paid') { Warn 'This company charges for use. See the price on its site and, if you can, set a spending limit.' }
    Say '  1. I will open the company''s site. Sign in with your account and accept the terms, if you agree.'
    Say '  2. Click "Create API key" and copy the key.'
    Say '  3. Come back to this window, right-click in it to paste, and press Enter.'
    Say '     The key shows as ***. It is encrypted here and not kept on the PC.'
    Write-Host "     $site"
    if (-not $Adb) { Start-Process $site }
    $out = Try-Tv "am broadcast -n $ASSISTANT/.SetupReceiver -a $ASSISTANT.PUBLICA"
    if ($out -notmatch 'data="([A-Za-z0-9+/=]+):([A-Za-z0-9+/=]+)"') { Warn 'The assistant did not answer on the TV. Open CHANGE-KEY in a little while.'; return }
    $p = New-Object System.Security.Cryptography.RSAParameters
    $p.Modulus = [Convert]::FromBase64String($Matches[1]); $p.Exponent = [Convert]::FromBase64String($Matches[2])
    $rsa = New-Object System.Security.Cryptography.RSACryptoServiceProvider
    $rsa.ImportParameters($p)
    while ($true) {
        $secure = Read-Host (T 'Paste the key and press Enter (or just Enter to leave it for later)') -AsSecureString
        if ($secure.Length -eq 0) { Warn 'No key for now. Open CHANGE-KEY whenever you like.'; return }
        $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
        try {
            $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr).Trim()
            $good = $plain -cmatch "^$prefix[A-Za-z0-9._-]{16,190}`$"
            if ($good) { $box = [Convert]::ToBase64String($rsa.Encrypt([Text.Encoding]::UTF8.GetBytes($plain), $true)) }
        } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr); $plain = $null }
        if (-not $good) { Warn 'That does not look like the whole {0} key. Copy it again on the site.' (T $name); continue }
        $out = Try-Tv "am broadcast -n $ASSISTANT/.SetupReceiver -a $ASSISTANT.CHAVE --es empresa $id --es dados '$box'"
        if ($null -eq $out) { Warn 'The TV did not answer.'; Say '  Check that it is on, on the same Wi-Fi as the PC, with debugging on, and that the address is right.'; continue }
        if ($out -notmatch 'GUARDADA') { Warn 'The TV did not keep the key. If its assistant is an old one, open INSTALL to update it.'; continue }
        if ($out -match 'NAO_ACEITA') { Warn 'Kept, but {0} has not accepted it yet. If the key is new, wait a minute; if not, copy it again.' (T $name) }
        else { Ok 'The key is on the TV and accepted: {0}.' (T $name) }
        return
    }
}

function Enable-Voice {
    Write-Host ''
    if ($script:fire) {
        Say 'On a Fire TV the remote''s microphone is Alexa''s only. Open "Agente" from the list of apps and type your question.'
        return
    }
    if ($script:sdk -lt 29) { Say 'On this Android the microphone button stays with its own assistant. Open "Agente" from the list of apps.'; return }
    Say 'The new assistant can take Google Assistant''s place on the microphone button.'
    if (-not (Yes 'Change it?')) { Warn 'Google Assistant stays on the microphone button.'; return }
    Tv "cmd role add-role-holder --user 0 android.app.role.ASSISTANT $ASSISTANT" | Out-Null
    Start-Sleep -Seconds 1
    if ((Setting 'assistant') -like "$ASSISTANT/*") { $script:voice = $true; Ok 'Assistant on the microphone button. The first time, the TV asks to use the microphone: choose allow.' }
    else { Warn 'This TV did not allow the change. You can still open "Agente" from the list of apps.' }
}

Run-Steps {
    Write-Host ''
    if ($KeyOnly) { Say 'Change the voice assistant''s key. It takes about 3 minutes.' }
    else {
        Say 'This puts a new home screen, the weather and a voice assistant on your TV.'
        Say 'Nothing already on it is deleted, and UNDO puts it back as it was. Keep the TV on and the remote at hand.'
        foreach ($a in 'weather', 'launcher', 'assistant') { if (-not (Test-Path -LiteralPath (Join-Path $root "apks\$a.apk"))) { Stop-Here 'A file is missing from the "apks" folder. Download the project again and extract everything.' } }
    }
    Prepare-Adb $Adb
    Connect-Tv
    if ($script:sdk -lt 26) { Stop-Here 'This TV has an Android older than 8, and the apps do not work on it. Nothing was changed.' }
    if ($KeyOnly) {
        $there = Installed $ASSISTANT
        if ($there -eq 'no') { Stop-Here 'The assistant is not on this TV yet. Open INSTALL.' }
        if ($there -ne 'yes') { Stop-Lost }
        Send-Key; Close-Port; return
    }
    $script:apps = @('weather', 'launcher')
    if ($script:sdk -ge 28) { $script:apps += 'assistant' }
    else { Warn 'This Android is older than 9. The home screen and the weather will be installed; the assistant does not work on it.' }
    Save-Before
    $script:isNew = (Installed $LAUNCHER) -eq 'no'   # in doubt, not new: the theme would erase the person's settings
    if ($script:isNew) {
        # An old list would say that files are there which are not.
        try {
            if (Test-Path -PathType Leaf -LiteralPath (Theme-File)) { Remove-Item -Force -LiteralPath (Theme-File) }
            [IO.File]::WriteAllText((Theme-File), '')
        } catch { Stop-Here 'The installer cannot write in its own folder. Move the project folder to another place, such as Documents, and open this again. Nothing was changed.' }
    }
    Install-Apps
    Title 'Turn everything on'
    if ($script:fire) { Enable-FireHome } else { Enable-Home; Enable-Buttons }
    if ($script:apps -contains 'assistant') { Enable-Voice; Send-Key }
    Close-Port
    Title 'Done'
    Say '  - Open the Weather app on the TV and choose your city.'
    if ($script:fire) { Say '  - Open the "Agente" app, choose Type and ask: "open YouTube".' }
    elseif ($script:voice) { Say '  - Press the microphone button, allow it, and say: "volume up".' }
    elseif ($script:apps -contains 'assistant') { Say '  - Open the "Agente" app from the list of apps and say: "volume up".' }
    Say '  - To make it yours, use "Launcher settings", at the top of the home screen.'
    Say '  - Changed your mind? Open UNDO.'
}

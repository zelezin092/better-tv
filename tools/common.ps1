# Used by INSTALL and UNDO: talks to the person, prepares Google's adb and connects to the TV.
$ErrorActionPreference = 'Stop'
$env:PSModulePath = "$PSHOME\Modules"   # opened from PowerShell 7, this one would find the modules of that one, which do not load here
$root = Split-Path $PSScriptRoot
$data = Join-Path $root 'data'
$port = 5138   # an adb of this installer's own: it does not disturb another one open on the PC
$LAUNCHER = 'com.gathin.tvhome'; $ASSISTANT = 'br.tv.agente'; $WEATHER = 'br.tv.clima'
$BUTTONS = "$LAUNCHER/$LAUNCHER.RemoteService"
$HOMEKEY = "$LAUNCHER/$LAUNCHER.HomeKeyService"   # Fire TV only: brings the new screen when Amazon's appears
$script:fire = $false
# $script:program is adb.exe. It cannot be called $script:adb: that would be the same variable as the -Adb parameter of whoever loads this file.

# The texts in the code are in English. In the language of Windows, or of -Language (en, es, fr or pt), each one is looked up in spanish.txt,
# french.txt or portuguese.txt: a line in English, the one below translated. INSTALL.sh, for Mac and Linux, uses the same files.
$texts = @{}
$translation = @{ es = 'spanish.txt'; fr = 'french.txt'; pt = 'portuguese.txt' }[$(if ($Language) { $Language } else { (Get-UICulture).TwoLetterISOLanguageName })]
if ($translation) {
    $lines = @(Get-Content -Encoding UTF8 -LiteralPath (Join-Path $PSScriptRoot $translation) | Where-Object { $_ })
    for ($i = 0; $i + 1 -lt $lines.Count; $i += 2) { $texts[$lines[$i].Trim()] = $lines[$i + 1].Trim() }
}
function T($t) {
    $x = $t
    if ($texts.ContainsKey($t.Trim())) { $x = $t.Replace($t.Trim(), $texts[$t.Trim()]) }
    if ($args.Count) { $x -f $args } else { $x }
}
function Say($t) { Write-Host (T $t @args) }
function Title($t) { Write-Host ''; Write-Host "== $(T $t) ==" -ForegroundColor Cyan }
function Ok($t) { Write-Host "  [OK] $(T $t @args)" -ForegroundColor Green }
function Warn($t) { Write-Host "  [!] $(T $t @args)" -ForegroundColor Yellow }
function Stop-Here($t) { throw "STOP:$(T $t @args)" }
function Ask($t) { "$(Read-Host (T $t))".Trim() }
function Yes($t) {
    while ($true) {
        $r = "$(Read-Host "$(T $t) $(T 'Type Y for yes or N for no')")".Trim()
        if ($r -match '^(s|sim|y|yes|si|sí|o|oui)$') { return $true }
        if ($r -match '^(n|nao|não|no|non)$') { return $false }
    }
}

function Adb {
    $before = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try { (& $script:program -P $port @args 2>&1 | ForEach-Object { "$_" }) -join "`n" } finally { $ErrorActionPreference = $before }
}
# An answer only counts when the TV itself ends it with this mark. Anything else (an error of adb, silence, half an answer) is never used as if the TV had said it.
$MARK = 'better-tv-end'
function Ask-Tv($command) {
    $r = Adb -s $script:tv shell "$command; echo $MARK"
    if ($r.Contains($MARK)) { $r.Replace($MARK, '').Trim() } else { $null }
}
# One command on the TV, or $null when it does not answer. No double quotes inside it: Windows PowerShell would lose them on the way.
# The TV may drop the connection while the person is away, creating the key for instance: then it connects again, once, if it is still the same TV.
function Try-Tv($command) {
    $r = Ask-Tv $command
    if ($null -ne $r) { return $r }
    Adb disconnect $script:tv | Out-Null; Adb connect $script:tv | Out-Null
    $number = "$(Ask-Tv 'getprop ro.serialno')"
    $same = $number -replace '[^A-Za-z0-9]', ''
    if (-not $same -or -not $script:serial) { return $null }
    if ($number.Contains("`n") -and $number.Contains($script:serial)) { Stop-Strange $number }   # the same TV, with a warning around the number
    if ($same -cne $script:serial) { Stop-Here 'Another device answered at the address of the TV, so this stopped. Open it again and type the address that the TV shows now.' }
    Ask-Tv $command
}
# For an answer that did come from the TV but has something else in it, such as a warning. Only for questions whose answer is no secret: the text is shown.
function Stop-Strange($text) {
    if (-not $text) { Stop-Lost }
    if ($script:serial) { $text = $text.Replace($script:serial, '***') }
    $text = $text -replace '\s*\n\s*', ' / ' -replace '[\x00-\x1f]', ''
    if ($text.Length -gt 150) { $text = $text.Substring(0, 150) + '...' }
    Stop-Here 'The TV answered something this installer does not understand, so it stopped. Show this text to whoever helps you: {0}' $text
}
function Stop-Lost { Stop-Here 'The TV stopped answering halfway. Check that it is on and open this again: repeating it does no harm.' }
# The same, for when nothing may go on without the answer.
function Tv($command) {
    $r = Try-Tv $command
    if ($null -eq $r) { Stop-Lost }
    $r
}
# A setting of the TV. It may be empty, but it never has spaces: a sentence there is an error, not a value to keep or to write back.
function Setting($name) {
    $r = Tv "settings get secure $name"
    if ($r -match "[\s']") { Stop-Strange $r }
    $r
}
# 'yes', 'no' or, in any doubt, 'unknown'. It is only 'no' when the TV finds itself (android) and not the app.
function Installed($app) {
    $r = Tv "pm path $app || (pm path android > /dev/null && echo none)"
    if ($r -match '(?m)^package:') { 'yes' } elseif ($r -ceq 'none') { 'no' } else { 'unknown' }
}

function Prepare-Adb([string]$Ready) {
    $zip = Join-Path $data 'platform-tools.zip'; $new = Join-Path $data 'new'; $folder = Join-Path $data 'platform-tools'
    try { New-Item -ItemType Directory -Force $data | Out-Null; [IO.File]::WriteAllText($zip, ''); Remove-Item -LiteralPath $zip }
    catch { Stop-Here 'The installer cannot write in its own folder. Move the project folder to another place, such as Documents, and open this again. Nothing was changed.' }
    $script:program = if ($Ready) { $Ready } else { Join-Path $folder 'adb.exe' }
    if (-not (Test-Path -LiteralPath $script:program)) {
        Say 'A free program from Google is needed: "platform-tools" (about 8 MB), which lets the PC talk to the TV.'
        Say 'It comes from Google''s site and stays in this folder. By downloading it you accept its terms:'
        Say '  https://developer.android.com/studio/releases/platform-tools'
        if (-not (Yes 'Download it now?')) { Stop-Here 'It is not possible to go on without that program. Nothing was changed.' }
        [Net.ServicePointManager]::SecurityProtocol = 'Tls12'
        $ProgressPreference = 'SilentlyContinue'
        # Extracted beside and moved only when whole: half a program would look ready the next time. No -OutFile: it fails in a folder with [ ].
        try {
            $reply = Invoke-WebRequest -UseBasicParsing 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip'
            [IO.File]::WriteAllBytes($zip, $reply.RawContentStream.ToArray())
            foreach ($old in $new, $folder) { if (Test-Path -LiteralPath $old) { Remove-Item -Recurse -Force -LiteralPath $old } }
            Expand-Archive -LiteralPath $zip -DestinationPath $new
            for ($i = 1; ; $i++) {   # an antivirus may hold the new files for a moment
                try { Move-Item -LiteralPath (Join-Path $new 'platform-tools') -Destination $folder; break } catch { if ($i -ge 5) { throw }; Start-Sleep -Seconds 1 }
            }
            Remove-Item -Recurse -Force -LiteralPath $zip, $new
        } catch { $script:program = $null; Stop-Here 'The download failed. Check this PC''s internet connection and open this again.' }
        Ok 'Downloaded.'
    }
    if (-not $Ready) {
        $owner = Get-AuthenticodeSignature -LiteralPath $script:program
        if ($owner.Status -ne 'Valid' -or $owner.SignerCertificate.Subject -notmatch 'O=Google LLC') {
            $script:program = $null   # or Run-Steps would still run it, to close it
            Stop-Here 'The downloaded program is not signed by Google, so it will not be used. Delete the "platform-tools" folder, inside "data", and try again.'
        }
    }
    # Network only: a phone plugged into USB is not touched and gets no prompt.
    $env:ADB_USB = '0'
    Adb --one-device none start-server | Out-Null
}

function Read-Address($question, [switch]$WithPort) {
    while ($true) {
        $r = (Ask $question) -replace '\s', '' -replace ',', '.'
        $ip = ($r -split ':')[0]; $p = ($r -split ':')[1]
        $good = $ip -match '^(\d{1,3}\.){3}\d{1,3}$' -and -not ($ip.Split('.') | Where-Object { [int]$_ -gt 255 })
        if (-not $good) { Warn 'It is four numbers separated by dots, like 192.168.1.50. Copy it from the TV screen.'; continue }
        if ($WithPort -and $p -notmatch '^\d{2,5}$') { Warn 'The end is missing, after the colon, as in 192.168.1.50:37123.'; continue }
        if ($WithPort) { return "${ip}:$p" } else { return $ip }
    }
}

function Is-Ready($address) { (Adb -s $address get-state) -match '(?m)^device\s*$' }

function Connect-WithCode {
    Write-Host ''
    Say 'On the TV: open "Wireless debugging" (press OK on the name) and turn the switch on.'
    Say 'Then choose "Pair device with pairing code". Leave that screen open.'
    while ($true) {
        $pair = Read-Address 'Type the "IP address & Port" shown there, colon included' -WithPort
        do { $code = (Ask 'Type the 6-digit code') -replace '\D', '' } until ($code.Length -eq 6)
        $r = Adb pair $pair $code
        if ($r -match 'Successfully paired') { Ok 'The TV accepted this PC.'; $script:door = $true; break }   # as in Connect-Tv: debugging is on already
        Warn 'That did not work. The code and the end of the address change every time.'
        Say '  Check that the PC and the TV are on the same Wi-Fi, go back one screen on the TV, open the code again and type the new numbers.'
    }
    $ip = ($pair -split ':')[0]
    for ($i = 0; $i -lt 8; $i++) {
        $found = [regex]::Match((Adb mdns services), "_adb-tls-connect\S*\s+($([regex]::Escape($ip)):\d+)")
        if ($found.Success) {
            $e = $found.Groups[1].Value
            Adb connect $e | Out-Null
            if (Is-Ready $e) { return $e }
        }
        Start-Sleep -Seconds 1
    }
    Write-Host ''
    Say 'One more number. On the TV, press Back once: the "Wireless debugging" screen shows another "IP address & Port".'
    while ($true) {
        $e = Read-Address 'Type that other address, colon included' -WithPort
        Adb connect $e | Out-Null
        if (Is-Ready $e) { return $e }
        Warn 'The TV did not answer at that address. Check the end: it differs from the one shown with the code.'
    }
}

function Connect-OverNetwork {
    Write-Host ''
    if ($script:fire) { Say 'The address is in Settings > My Fire TV > About > Network, under "IP Address".' }
    else {
        Say 'On the TV: turn on "USB debugging" (some say "Network debugging" or "ADB debugging").'
        Say 'The TV''s address is in Settings > Network & Internet > (your Wi-Fi) > "IP address".'
    }
    while ($true) {
        $e = "$(Read-Address 'Type the TV''s IP address'):5555"
        $r = Adb connect $e
        if ($r -match 'connected to|authenticate') {
            $script:door = $true   # it answers: debugging is on already
            if (-not (Is-Ready $e)) { Say '  Look at the TV: tick "Always allow" and choose Allow or OK.' }
            for ($i = 0; $i -lt 60; $i++) {
                if (Is-Ready $e) { return $e }
                Start-Sleep -Seconds 1
                if ($i % 5 -eq 4) { Adb connect $e | Out-Null }
            }
            Warn 'The TV did not give permission. If it never asked, turn debugging off and on and try again.'
        } else {
            Warn 'The TV did not answer.'
            Say '  Check that it is on, on the same Wi-Fi as the PC, with debugging on, and that the address is right.'
        }
        Say '  If this goes on, the device may not accept installation over the network. To give up, close this window: nothing was changed.'
        if ($script:fire) { continue }
        if (Yes 'Does the TV have a "Wireless debugging" option? If it does, use that one.') { return Connect-WithCode }
    }
}

function Connect-Tv {
    Title 'Let this PC reach the TV'
    Say 'The PC and the TV must be on the same Wi-Fi. Names may differ a little from one TV to another.'
    $script:fire = Yes 'Is the device an Amazon Fire TV?'
    Write-Host ''
    if ($script:fire) {
        Say '  1. On the TV, open Settings (the gear) > My Fire TV > About.'
        Say '     Look at "Software Version". If it says Vega OS, or starts with 1, stop here: that model'
        Say '     does not run Android apps, and there is no way to install this on it.'
        Say '  2. Press the centre button 7 times on the first item in the list, the device''s name.'
        Say '  3. Press Back, open "Developer options" and turn on "ADB debugging".'
        $script:tv = Connect-OverNetwork
    } else {
        Say '  1. On the TV, open Settings (the gear) > System > About.'
        Say '     On some devices it is Settings > Device Preferences > About.'
        Say '  2. Go down to "Android TV OS build" (or "Build", or "Build number") and press OK 7 times in a row.'
        Say '     It says "You are now a developer".'
        Say '  3. Press Back once and open "Developer options".'
        Write-Host ''
        Say 'Go down the list. Which of these do you see?'
        Say '  1 = Wireless debugging   (if it is there, choose this one)'
        Say '  2 = only USB debugging, Network debugging or ADB debugging'
        do { $choice = Ask 'Type 1 or 2' } until ($choice -match '^[12]$')
        $script:tv = if ($choice -eq '1') { Connect-WithCode } else { Connect-OverNetwork }
    }
    $script:door = $true   # debugging is on: whoever stops from here on is reminded of it, until Close-Port says how it ended
    $script:serial = ''   # of the TV of now: until it is known, there is no connecting again
    $script:serial = (Tv 'getprop ro.serialno') -replace '[^A-Za-z0-9]', ''
    $script:model = Tv 'getprop ro.product.model'
    $number = Tv 'getprop ro.build.version.sdk'
    if ($number -notmatch '^\d{1,4}$') { Stop-Strange $number }
    $script:sdk = [int]$number
    Ok 'Connected: {0}, Android {1}' $script:model (Tv 'getprop ro.build.version.release')
    $features = Tv 'pm list features'
    if ($features -notmatch 'feature:') { Stop-Strange $features }   # without the list, a phone would not be recognized
    $script:fire = $features -match 'amazon\.hardware\.fire_tv'   # what the device says counts, not the answer
    if (-not $script:fire -and $features -notmatch 'android\.software\.leanback') {
        # Some boxes use plain Android. A phone gives itself away by its telephony.
        if ($features -match 'android\.hardware\.telephony\b') { Stop-Here 'This device does not look like a TV. Nothing was changed.' }
        if (-not (Yes 'This device does not say it is an Android TV. Is it a box plugged into a TV?')) { Stop-Here 'This device does not look like a TV. Nothing was changed.' }
        Warn 'Some parts may not work on it. UNDO puts it back as it was.'
    }
    if (-not (Yes 'Is this your TV?')) { Stop-Here 'Then the address belonged to another device. Nothing was changed.' }
}

function Current-Home {
    $r = Tv 'cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME'
    if (-not $r) { Stop-Lost }
    ($r -split "`n")[-1].Trim()
}
function Before-File { Join-Path $data "before-$($script:serial).json" }
# Only while the theme has not arrived whole on a TV where the launcher was new: the files that did arrive, one per line.
function Theme-File { Join-Path $data "theme-$($script:serial).txt" }

function Close-Port {
    Title 'Close the door'
    Say 'Debugging was only needed to install. While it is on, another device on your Wi-Fi could try to change the TV.'
    if (-not (Yes 'Turn debugging off now? (recommended)')) { Warn 'It was left on. To turn it off: Developer options, on the TV.'; $script:door = $false; return }
    # The mark comes first: turning debugging off cuts the conversation. So there is no asking again, only a second try from the start.
    $heard = $false
    for ($i = 0; $i -lt 2 -and -not $heard; $i++) {
        if ($null -eq (Try-Tv 'true')) { break }
        $heard = (Adb -s $script:tv shell "echo $MARK; settings put global adb_wifi_enabled 0; settings put global adb_enabled 0").Contains($MARK)
    }
    $script:door = $false
    if (-not $heard) { Warn 'The TV did not answer.'; Warn 'It was not possible to confirm that debugging is off. Look on the TV, in Developer options.'; return }
    Start-Sleep -Seconds 3
    $c = New-Object Net.Sockets.TcpClient
    $ip, $p = $script:tv -split ':'
    # Only a refusal proves it: the TV is there and the door is closed. Silence may be a TV that went off before obeying. Windows itself takes about 2 seconds to tell a refusal.
    $open = $refused = $false
    try { $open = $c.ConnectAsync($ip, [int]$p).Wait(6000) } catch { $refused = "$($_.Exception.GetBaseException().SocketErrorCode)" -eq 'ConnectionRefused' } finally { $c.Close() }
    if ($open) { Warn 'The TV still answers. Turn debugging off on the TV, in Developer options, and restart it.' }
    elseif ($refused) { Ok 'Debugging is off.' }
    else { Warn 'It was not possible to confirm that debugging is off. Look on the TV, in Developer options.' }
}

# Runs everything and turns an error into one sentence, with no red programmer text.
function Run-Steps([scriptblock]$steps) {
    try { & $steps }
    catch {
        Write-Host ''
        if ("$_" -like 'STOP:*') { Write-Host "$_".Substring(5) -ForegroundColor Red }
        else {
            Write-Host (T 'Something unexpected happened. You can open this again: repeating it does no harm.') -ForegroundColor Red
            Write-Host "$(T 'If it keeps happening, show this line to whoever helps you:') $_ ($($_.InvocationInfo.ScriptLineNumber))"
        }
    } finally {
        if ($script:program -and (Test-Path -LiteralPath $script:program)) { Adb kill-server | Out-Null }
        if ($script:door) { Warn 'Debugging may still be on. To turn it off: Developer options, on the TV.' }
    }
}

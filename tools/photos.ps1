# Sends the person's own pictures to the TV, for the wallpaper and the screensaver. Opened by PHOTOS.cmd.
# They go from the folder to the TV's home screen and nowhere else. There a picture is called by the SHA-256 of its file. Its name, and the
# answers of adb that have it, are never shown nor written down: only numbers are said.
param([string]$Adb, [string]$Language)
. (Join-Path $PSScriptRoot 'common.ps1')
$folder = Join-Path $root 'photos'
$uri = "content://$LAUNCHER.theme/photos"
$box = '/data/local/tmp/better-tv'   # where a picture is on its way: closed to the TV's other apps, which can read the folder it is in
$most = 200; $heavy = 40MB   # as in Photos.java, of the home screen

# The pictures of the folder, by sum, in $script:here: the same one twice counts once. The files too big for the TV, the ones of other
# kinds and the ones that cannot be read are only counted.
function Read-Folder {
    $script:here = [ordered]@{}; $script:big = $script:others = $script:locked = 0
    foreach ($f in Get-ChildItem -LiteralPath $folder -Recurse -File -ErrorAction SilentlyContinue -ErrorVariable missed) {
        if ($f.FullName.Substring($folder.Length) -match '\\\.') { continue }   # what a Mac or a phone keeps hidden
        if ($f.Extension -notmatch '^\.(jpe?g|png|webp|hei[cf])$') { $script:others++; continue }
        if ($f.Length -gt $heavy) { $script:big++; continue }
        try { $script:here[(Get-FileHash -LiteralPath $f.FullName -ErrorAction Stop).Hash.ToLower()] = $f.FullName } catch { $script:locked++ }
    }
    $script:locked += @($missed).Count
    # A link to a folder somewhere else is not entered. The person sees its pictures here, so nothing may be taken for gone.
    $script:locked += @(Get-ChildItem -LiteralPath $folder -Recurse -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.LinkType -and $_.FullName.Substring($folder.Length) -notmatch '\\\.' }).Count
}

# The photos of the TV, by sum, in $script:there. False when its home screen does not know about them.
function Read-Tv {
    $r = Tv "content query --uri $uri"
    $script:there = @([regex]::Matches($r, 'photo=([0-9a-f]{64})') | ForEach-Object { $_.Groups[1].Value })
    $r -match 'photo=ready'
}

function Remove-Photos($gone) {
    if ($gone.Count -eq $script:there.Count) { Tv "content delete --uri $uri" | Out-Null; return }
    for ($i = 0; $i -lt $gone.Count; $i += 10) {
        Tv (($gone[$i..([Math]::Min($i + 10, $gone.Count) - 1)] | ForEach-Object { "content delete --uri $uri/$_" }) -join '; ') | Out-Null
    }
}

# Leaves in $script:tried the ones the TV had the chance to open, and in $script:full whether its room ended.
function Send-Photos($new) {
    $script:tried = @(); $script:full = $false
    if (-not $new.Count) { return }
    $script:boxed = $true
    $r = Tv "rm -rf $box; mkdir $box && chmod 700 $box && echo made"
    if ($r -cne 'made') { Stop-Strange $r }
    $n = 0
    foreach ($sum in $new) {
        $n++
        Write-Host "`r  $(T 'Sending {0} of {1}' $n $new.Count) " -NoNewline
        $good = $false
        for ($i = 0; $i -lt 2 -and -not $good -and -not $script:full; $i++) {   # the connection may drop on the way: the file goes again, from the start
            $r = Adb -s $script:tv push $script:here[$sum] "$box/photo"
            if ($r -match '1 file pushed') {
                $r = Try-Tv "content write --uri $uri/$sum < $box/photo; rm -f $box/photo"
                $good = $null -ne $r -and $r -notmatch 'Error|Exception|No such file'
                $script:full = $r -match 'no more room for photos'
            } else { $script:full = $r -match 'No space left on device'; $r = Try-Tv 'true' }
            if ($null -eq $r) { Write-Host ''; Stop-Lost }
        }
        if ($script:full) { break }
        $script:tried += $sum
    }
    Write-Host ''
}

$script:boxed = $false
function Clear-Box { if ($script:boxed) { Adb -s $script:tv shell "rm -rf $box" | Out-Null; $script:boxed = $false } }

Run-Steps {
    Write-Host ''
    Say 'This sends your own pictures to the TV, for the wallpaper and the screensaver.'
    Say 'They go from this computer to the TV and nowhere else. The TV keeps a copy of each one in the size of its screen, without the data on where and when it was taken.'
    try { [IO.Directory]::CreateDirectory($folder) | Out-Null }
    catch { Stop-Here 'The installer cannot write in its own folder. Move the project folder to another place, such as Documents, and open this again. Nothing was changed.' }
    Read-Folder
    if (-not $script:here.Count) {
        Write-Host ''
        Say 'Put a copy of your pictures (JPG, PNG, WEBP or HEIC) in this folder:'
        Write-Host "  $folder"
        Ask 'Press Enter when they are there, or to only take photos off the TV' | Out-Null
        Read-Folder
    }
    Prepare-Adb $Adb
    Connect-Tv
    Title 'Your photos'
    Tv "rm -rf $box" | Out-Null   # one that a lost connection left on its way: it still has everything the camera wrote, and must not wait for a new photo
    if ((Installed $LAUNCHER) -eq 'no') { Stop-Here 'The new home screen is not on this TV yet. Open INSTALL.' }
    if (-not (Read-Tv)) { Stop-Here 'The home screen of this TV does not know about photos yet. Open INSTALL to update it, and then open this again.' }
    Say 'Pictures in the folder: {0}. Photos on the TV: {1}.' $script:here.Count $script:there.Count
    if ($script:others) { Say '  Files of other kinds, left alone: {0}' $script:others }
    $gone = @($script:there | Where-Object { -not $script:here.Contains($_) })
    if ($script:locked) { Warn 'Files that could not be read on this computer: {0}. To be safe, no photo will be taken off the TV now.' $script:locked }
    elseif ($gone.Count) {
        Say 'On the TV and not in this folder: {0}' $gone.Count
        if (Yes 'Take them off the TV?') { Remove-Photos $gone }
    }
    try { Send-Photos @($script:here.Keys | Where-Object { $script:there -notcontains $_ }) } finally { Clear-Box }
    if (-not (Read-Tv)) { Stop-Lost }
    $failed = $script:big + @($script:tried | Where-Object { $script:there -notcontains $_ }).Count
    if ($failed) { Warn 'Pictures the TV could not open: {0}. They are broken, too big or of a kind it does not know. Saved again as JPG, they usually work.' $failed }
    if ($script:full) { Warn 'The TV has no room for more photos. It takes up to {0}, and always keeps some space free.' $most }
    Ok 'Photos on the TV: {0}' $script:there.Count
    if ($script:there.Count) { Say 'To see them, on the TV: Launcher settings > Wallpaper > My photos. Only in the screensaver: Launcher settings > Screensaver > Pictures.' }
    Close-Port
}

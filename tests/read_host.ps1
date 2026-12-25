# Runs one of the Windows installer's scripts, answering its questions from a file, one answer per line.
param($Script, $Answers, $Adb, $Language, [switch]$KeyOnly, $Download)
[Console]::OutputEncoding = New-Object Text.UTF8Encoding $false
$global:queue = [Collections.Queue]@(Get-Content -Encoding UTF8 $Answers)
function global:Read-Host($Prompt, [switch]$AsSecureString) {
    if (-not $global:queue.Count) { throw "STOP:NO ANSWER FOR: $Prompt" }
    $answer = $global:queue.Dequeue()
    Write-Host "${Prompt}: $(if ($AsSecureString) { '***' } else { $answer })"
    if (-not $AsSecureString) { return $answer }
    $secret = New-Object Security.SecureString
    $answer.ToCharArray() | ForEach-Object { $secret.AppendChar($_) }
    $secret
}
# Nothing is downloaded: the installer gets this file instead.
function global:Invoke-WebRequest {
    if (-not $Download) { throw 'the tests do not download' }
    @{ RawContentStream = New-Object IO.MemoryStream (, [IO.File]::ReadAllBytes($Download)) }
}
# An antivirus holds the new files the first time.
$global:held = $true
function global:Move-Item {
    if ($global:held) { $global:held = $false; throw 'the file is in use' }
    Microsoft.PowerShell.Management\Move-Item @args
}
$options = @{ Adb = $Adb; Language = $Language }
if ($KeyOnly) { $options.KeyOnly = $true }
& $Script @options 6>&1 | ForEach-Object { "$_" }
"LEFT:$($global:queue.Count)"

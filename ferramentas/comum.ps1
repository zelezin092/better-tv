# Usado pelo INSTALAR e pelo DESFAZER: fala com a pessoa, prepara o adb do Google e conecta na TV.
$ErrorActionPreference = 'Stop'
$raiz = Split-Path $PSScriptRoot
$dados = Join-Path $raiz 'dados'
$porta = 5138   # um adb só deste instalador: não atrapalha outro que esteja aberto no PC
$LAUNCHER = 'com.gathin.tvhome'; $AGENTE = 'br.tv.agente'; $CLIMA = 'br.tv.clima'
$BOTOES = "$LAUNCHER/$LAUNCHER.RemoteService"

function Titulo($t) { Write-Host ''; Write-Host "== $t ==" -ForegroundColor Cyan }
function Certo($t) { Write-Host "  [OK] $t" -ForegroundColor Green }
function Aviso($t) { Write-Host "  [!] $t" -ForegroundColor Yellow }
function Parar($t) { throw "PARAR:$t" }
function Perguntar($t) { "$(Read-Host $t)".Trim() }
function Sim($t) {
    while ($true) {
        $r = Perguntar "$t Digite S para sim ou N para não"
        if ($r -match '^(s|sim)$') { return $true }
        if ($r -match '^(n|nao|não)$') { return $false }
    }
}

function Adb {
    $antes = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try { (& $script:adb -P $porta @args 2>&1 | ForEach-Object { "$_" }) -join "`n" } finally { $ErrorActionPreference = $antes }
}
# Um comando na TV. Sem aspas duplas dentro dele: o PowerShell do Windows as perderia no caminho.
function Tv($comando) { (Adb -s $script:tv shell $comando).Trim() }

function Preparar-Adb([string]$Pronto) {
    New-Item -ItemType Directory -Force $dados | Out-Null
    $script:adb = if ($Pronto) { $Pronto } else { Join-Path $dados 'platform-tools\adb.exe' }
    if (-not (Test-Path $script:adb)) {
        Write-Host 'Falta um programa gratuito do Google, o "platform-tools" (uns 8 MB), que faz o PC conversar com a TV.'
        Write-Host 'Ele vem do site do Google e fica só nesta pasta. Ao baixar, você aceita os termos dele:'
        Write-Host '  https://developer.android.com/studio/releases/platform-tools'
        if (-not (Sim 'Posso baixar agora?')) { Parar 'Sem esse programa não dá para continuar. Nada foi mudado.' }
        $zip = Join-Path $dados 'platform-tools.zip'
        [Net.ServicePointManager]::SecurityProtocol = 'Tls12'
        $ProgressPreference = 'SilentlyContinue'
        try { Invoke-WebRequest -UseBasicParsing 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' -OutFile $zip }
        catch { Parar 'Não consegui baixar. Confira a internet do PC e abra de novo.' }
        Expand-Archive -Force $zip $dados
        Remove-Item $zip
        Certo 'Baixado.'
    }
    if (-not $Pronto) {
        $dono = Get-AuthenticodeSignature $script:adb
        if ($dono.Status -ne 'Valid' -or $dono.SignerCertificate.Subject -notmatch 'O=Google LLC') { Parar 'O programa baixado não tem a assinatura do Google, então não vou usá-lo. Apague a pasta "dados" e tente de novo.' }
    }
    # Só a rede: um celular ligado no USB não é tocado nem recebe pergunta.
    $env:ADB_USB = '0'
    Adb --one-device nenhum start-server | Out-Null
}

function Ler-Endereco($pergunta, [switch]$ComPorta) {
    while ($true) {
        $r = (Perguntar $pergunta) -replace '\s', '' -replace ',', '.'
        $ip = ($r -split ':')[0]; $p = ($r -split ':')[1]
        $bom = $ip -match '^(\d{1,3}\.){3}\d{1,3}$' -and -not ($ip.Split('.') | Where-Object { [int]$_ -gt 255 })
        if (-not $bom) { Aviso 'São quatro números separados por ponto, como 192.168.1.50. Copie da tela da TV.'; continue }
        if ($ComPorta -and $p -notmatch '^\d{2,5}$') { Aviso 'Faltou o final, depois dos dois pontos, como em 192.168.1.50:37123.'; continue }
        if ($ComPorta) { return "${ip}:$p" } else { return $ip }
    }
}

function Pronta($endereco) { (Adb -s $endereco get-state) -match '(?m)^device\s*$' }

function Conectar-ComCodigo {
    Write-Host ''
    Write-Host 'Na TV: entre em "Depuração por Wi-Fi" (aperte OK no nome) e ligue a chavinha.'
    Write-Host 'Depois escolha "Parear o dispositivo com um código de pareamento". Deixe essa tela aberta.'
    while ($true) {
        $par = Ler-Endereco 'Digite o "Endereço IP e porta" que apareceu, com os dois pontos' -ComPorta
        do { $codigo = (Perguntar 'Digite o código de 6 números') -replace '\D', '' } until ($codigo.Length -eq 6)
        $r = Adb pair $par $codigo
        if ($r -match 'Successfully paired') { Certo 'A TV aceitou este PC.'; break }
        Aviso 'Não deu certo. O código e o final do endereço mudam toda vez.'
        Write-Host '  Confira se o PC e a TV estão no mesmo Wi-Fi, volte uma tela na TV, abra o código de novo e digite os números novos.'
    }
    $ip = ($par -split ':')[0]
    for ($i = 0; $i -lt 8; $i++) {
        $achado = [regex]::Match((Adb mdns services), "_adb-tls-connect\S*\s+($([regex]::Escape($ip)):\d+)")
        if ($achado.Success) {
            $e = $achado.Groups[1].Value
            Adb connect $e | Out-Null
            if (Pronta $e) { return $e }
        }
        Start-Sleep -Seconds 1
    }
    Write-Host ''
    Write-Host 'Falta um número. Na TV, aperte Voltar uma vez: a tela "Depuração por Wi-Fi" mostra outro "Endereço IP e porta".'
    while ($true) {
        $e = Ler-Endereco 'Digite esse outro endereço, com os dois pontos' -ComPorta
        Adb connect $e | Out-Null
        if (Pronta $e) { return $e }
        Aviso 'A TV não respondeu nesse endereço. Confira o final, que é diferente do que veio com o código.'
    }
}

function Conectar-PelaRede {
    Write-Host ''
    Write-Host 'Na TV: ligue "Depuração USB" (em algumas aparece "Depuração de rede" ou "Depuração ADB").'
    Write-Host 'O endereço da TV fica em Configurações > Rede e Internet > (o seu Wi-Fi) > "Endereço IP".'
    while ($true) {
        $e = "$(Ler-Endereco 'Digite o endereço IP da TV'):5555"
        $r = Adb connect $e
        if ($r -match 'connected to|authenticate') {
            if (-not (Pronta $e)) { Write-Host '  Olhe para a TV: marque "Sempre permitir" e escolha Permitir ou OK.' }
            for ($i = 0; $i -lt 60; $i++) {
                if (Pronta $e) { return $e }
                Start-Sleep -Seconds 1
                if ($i % 5 -eq 4) { Adb connect $e | Out-Null }
            }
            Aviso 'A TV não deu a permissão. Se a pergunta não apareceu, desligue e ligue a depuração e tente de novo.'
        } else {
            Aviso 'A TV não respondeu.'
            Write-Host '  Confira se ela está ligada, no mesmo Wi-Fi do PC, com a depuração ligada, e se o endereço está certo.'
        }
        if (Sim 'A TV tem a opção "Depuração por Wi-Fi"? Se tiver, o caminho é por ela.') { return Conectar-ComCodigo }
    }
}

function Conectar {
    Titulo 'Liberar a TV para este PC'
    Write-Host 'PC e TV precisam estar no mesmo Wi-Fi. Os nomes podem mudar um pouco de uma TV para outra.'
    Write-Host '  1. Na TV, abra Configurações (a engrenagem) > Sistema > Sobre.'
    Write-Host '     Em alguns aparelhos é Configurações > Preferências do dispositivo > Sobre.'
    Write-Host '  2. Desça até "Versão do SO do Android TV" (ou "Build") e aperte OK 7 vezes seguidas.'
    Write-Host '     Aparece "Você agora é um desenvolvedor".'
    Write-Host '  3. Aperte Voltar uma vez e entre em "Opções do desenvolvedor".'
    Write-Host ''
    Write-Host 'Desça na lista. Qual destas opções aparece?'
    Write-Host '  1 = Depuração por Wi-Fi, ou Depuração sem fio   (se aparecer, escolha esta)'
    Write-Host '  2 = só Depuração USB, Depuração de rede ou Depuração ADB'
    do { $qual = Perguntar 'Digite 1 ou 2' } until ($qual -match '^[12]$')
    $script:tv = if ($qual -eq '1') { Conectar-ComCodigo } else { Conectar-PelaRede }
    $script:modelo = Tv 'getprop ro.product.model'
    $script:sdk = [int]((Tv 'getprop ro.build.version.sdk') -replace '\D', '')
    $script:serie = (Tv 'getprop ro.serialno') -replace '[^A-Za-z0-9]', ''
    Certo "Conectado: $($script:modelo), Android $(Tv 'getprop ro.build.version.release')"
    if ((Tv 'pm list features') -notmatch 'android\.software\.leanback') { Parar 'Este aparelho não parece ser uma TV. Nada foi mudado.' }
    if (-not (Sim 'É esta a sua TV?')) { Parar 'Então o endereço era de outro aparelho. Nada foi mudado.' }
}

function Inicio-Atual { ((Tv 'cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME') -split "`n")[-1].Trim() }
function Arquivo-Antes { Join-Path $dados "antes-$($script:serie).json" }

function Fechar-Porta {
    Titulo 'Fechar a porta'
    Write-Host 'A depuração serviu só para instalar. Ligada, outro aparelho do seu Wi-Fi pode tentar mexer na TV.'
    if (-not (Sim 'Posso desligar a depuração agora? (recomendado)')) { Aviso 'Ficou ligada. Para desligar: Opções do desenvolvedor, na TV.'; return }
    Tv 'settings put global adb_wifi_enabled 0; settings put global adb_enabled 0' | Out-Null
    Start-Sleep -Seconds 3
    $c = New-Object Net.Sockets.TcpClient
    $ip, $p = $script:tv -split ':'
    try { $aberta = $c.ConnectAsync($ip, [int]$p).Wait(2500) } catch { $aberta = $false } finally { $c.Close() }
    if ($aberta) { Aviso 'A porta ainda responde. Desligue a depuração na TV, em Opções do desenvolvedor, e reinicie a TV.' }
    else { Certo 'Depuração desligada.' }
}

# Roda tudo e transforma um erro em uma frase, sem texto vermelho de programador.
function Rodar([scriptblock]$passos) {
    try { & $passos }
    catch {
        Write-Host ''
        if ("$_" -like 'PARAR:*') { Write-Host "$_".Substring(6) -ForegroundColor Red }
        else {
            Write-Host 'Algo inesperado aconteceu. Pode abrir de novo: repetir não estraga nada.' -ForegroundColor Red
            Write-Host "Se continuar, mostre esta linha a quem for ajudar: $_ ($($_.InvocationInfo.ScriptLineNumber))"
        }
    } finally {
        if ($script:adb -and (Test-Path $script:adb)) { Adb kill-server | Out-Null }
    }
}

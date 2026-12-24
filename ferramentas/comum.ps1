# Usado pelo INSTALAR e pelo DESFAZER: fala com a pessoa, prepara o adb do Google e conecta na TV.
$ErrorActionPreference = 'Stop'
$raiz = Split-Path $PSScriptRoot
$dados = Join-Path $raiz 'dados'
$porta = 5138   # um adb só deste instalador: não atrapalha outro que esteja aberto no PC
$LAUNCHER = 'com.gathin.tvhome'; $AGENTE = 'br.tv.agente'; $CLIMA = 'br.tv.clima'
$BOTOES = "$LAUNCHER/$LAUNCHER.RemoteService"
$CASINHA = "$LAUNCHER/$LAUNCHER.HomeKeyService"   # só no Fire TV: traz a tela nova quando a da Amazon aparece
$script:fire = $false
# $script:programa é o adb.exe. Não pode se chamar $script:adb: seria a mesma variável que o parâmetro -Adb de quem carrega este arquivo.

# Os textos do código são em português. Com -Ingles, cada um é procurado em textos-ingles.txt: uma linha em português, a de baixo em inglês.
$textos = @{}
if ($Ingles) {
    $linhas = @(Get-Content -Encoding UTF8 (Join-Path $PSScriptRoot 'textos-ingles.txt') | Where-Object { $_ })
    for ($i = 0; $i + 1 -lt $linhas.Count; $i += 2) { $textos[$linhas[$i].Trim()] = $linhas[$i + 1].Trim() }
}
function T($t) {
    $x = $t
    if ($textos.ContainsKey($t.Trim())) { $x = $t.Replace($t.Trim(), $textos[$t.Trim()]) }
    if ($args.Count) { $x -f $args } else { $x }
}
function Diz($t) { Write-Host (T $t @args) }
function Titulo($t) { Write-Host ''; Write-Host "== $(T $t) ==" -ForegroundColor Cyan }
function Certo($t) { Write-Host "  [OK] $(T $t @args)" -ForegroundColor Green }
function Aviso($t) { Write-Host "  [!] $(T $t @args)" -ForegroundColor Yellow }
function Parar($t) { throw "PARAR:$(T $t @args)" }
function Perguntar($t) { "$(Read-Host (T $t))".Trim() }
function Sim($t) {
    while ($true) {
        $r = "$(Read-Host "$(T $t) $(T 'Digite S para sim ou N para não')")".Trim()
        if ($r -match '^(s|sim|y|yes)$') { return $true }
        if ($r -match '^(n|nao|não|no)$') { return $false }
    }
}

function Adb {
    $antes = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try { (& $script:programa -P $porta @args 2>&1 | ForEach-Object { "$_" }) -join "`n" } finally { $ErrorActionPreference = $antes }
}
# Um comando na TV. Sem aspas duplas dentro dele: o PowerShell do Windows as perderia no caminho.
function Tv($comando) { (Adb -s $script:tv shell $comando).Trim() }

function Preparar-Adb([string]$Pronto) {
    New-Item -ItemType Directory -Force $dados | Out-Null
    $script:programa = if ($Pronto) { $Pronto } else { Join-Path $dados 'platform-tools\adb.exe' }
    if (-not (Test-Path $script:programa)) {
        Diz 'Falta um programa gratuito do Google, o "platform-tools" (uns 8 MB), que faz o PC conversar com a TV.'
        Diz 'Ele vem do site do Google e fica só nesta pasta. Ao baixar, você aceita os termos dele:'
        Diz '  https://developer.android.com/studio/releases/platform-tools'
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
        $dono = Get-AuthenticodeSignature $script:programa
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
    Diz 'Na TV: entre em "Depuração por Wi-Fi" (aperte OK no nome) e ligue a chavinha.'
    Diz 'Depois escolha "Parear o dispositivo com um código de pareamento". Deixe essa tela aberta.'
    while ($true) {
        $par = Ler-Endereco 'Digite o "Endereço IP e porta" que apareceu, com os dois pontos' -ComPorta
        do { $codigo = (Perguntar 'Digite o código de 6 números') -replace '\D', '' } until ($codigo.Length -eq 6)
        $r = Adb pair $par $codigo
        if ($r -match 'Successfully paired') { Certo 'A TV aceitou este PC.'; break }
        Aviso 'Não deu certo. O código e o final do endereço mudam toda vez.'
        Diz '  Confira se o PC e a TV estão no mesmo Wi-Fi, volte uma tela na TV, abra o código de novo e digite os números novos.'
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
    Diz 'Falta um número. Na TV, aperte Voltar uma vez: a tela "Depuração por Wi-Fi" mostra outro "Endereço IP e porta".'
    while ($true) {
        $e = Ler-Endereco 'Digite esse outro endereço, com os dois pontos' -ComPorta
        Adb connect $e | Out-Null
        if (Pronta $e) { return $e }
        Aviso 'A TV não respondeu nesse endereço. Confira o final, que é diferente do que veio com o código.'
    }
}

function Conectar-PelaRede {
    Write-Host ''
    if ($script:fire) { Diz 'O endereço fica em Configurações > Minha Fire TV > Sobre > Rede, em "Endereço IP".' }
    else {
        Diz 'Na TV: ligue "Depuração USB" (em algumas aparece "Depuração de rede" ou "Depuração ADB").'
        Diz 'O endereço da TV fica em Configurações > Rede e Internet > (o seu Wi-Fi) > "Endereço IP".'
    }
    while ($true) {
        $e = "$(Ler-Endereco 'Digite o endereço IP da TV'):5555"
        $r = Adb connect $e
        if ($r -match 'connected to|authenticate') {
            if (-not (Pronta $e)) { Diz '  Olhe para a TV: marque "Sempre permitir" e escolha Permitir ou OK.' }
            for ($i = 0; $i -lt 60; $i++) {
                if (Pronta $e) { return $e }
                Start-Sleep -Seconds 1
                if ($i % 5 -eq 4) { Adb connect $e | Out-Null }
            }
            Aviso 'A TV não deu a permissão. Se a pergunta não apareceu, desligue e ligue a depuração e tente de novo.'
        } else {
            Aviso 'A TV não respondeu.'
            Diz '  Confira se ela está ligada, no mesmo Wi-Fi do PC, com a depuração ligada, e se o endereço está certo.'
        }
        Diz '  Se continuar assim, este aparelho pode não aceitar instalação pela rede. Para desistir, feche esta janela: nada foi mudado.'
        if ($script:fire) { continue }
        if (Sim 'A TV tem a opção "Depuração por Wi-Fi"? Se tiver, o caminho é por ela.') { return Conectar-ComCodigo }
    }
}

function Conectar {
    Titulo 'Liberar a TV para este PC'
    Diz 'PC e TV precisam estar no mesmo Wi-Fi. Os nomes podem mudar um pouco de uma TV para outra.'
    $script:fire = Sim 'O aparelho é um Fire TV, da Amazon?'
    Write-Host ''
    if ($script:fire) {
        Diz '  1. Na TV, abra Configurações (a engrenagem) > Minha Fire TV > Sobre.'
        Diz '     Veja a "Versão do software". Se ela disser Vega OS, ou começar com 1, pare aqui: esse modelo'
        Diz '     não aceita apps de Android, e não há como instalar.'
        Diz '  2. Aperte o botão do meio 7 vezes no primeiro item da lista, o nome do aparelho.'
        Diz '  3. Aperte Voltar, entre em "Opções do desenvolvedor" e ligue "Depuração ADB".'
        $script:tv = Conectar-PelaRede
    } else {
        Diz '  1. Na TV, abra Configurações (a engrenagem) > Sistema > Sobre.'
        Diz '     Em alguns aparelhos é Configurações > Preferências do dispositivo > Sobre.'
        Diz '  2. Desça até "Versão do SO do Android TV" (ou "Build", ou "Número da versão") e aperte OK 7 vezes seguidas.'
        Diz '     Aparece "Você agora é um desenvolvedor".'
        Diz '  3. Aperte Voltar uma vez e entre em "Opções do desenvolvedor".'
        Write-Host ''
        Diz 'Desça na lista. Qual destas opções aparece?'
        Diz '  1 = Depuração por Wi-Fi, ou Depuração sem fio   (se aparecer, escolha esta)'
        Diz '  2 = só Depuração USB, Depuração de rede ou Depuração ADB'
        do { $qual = Perguntar 'Digite 1 ou 2' } until ($qual -match '^[12]$')
        $script:tv = if ($qual -eq '1') { Conectar-ComCodigo } else { Conectar-PelaRede }
    }
    $script:modelo = Tv 'getprop ro.product.model'
    $script:sdk = [int]((Tv 'getprop ro.build.version.sdk') -replace '\D', '')
    $script:serie = (Tv 'getprop ro.serialno') -replace '[^A-Za-z0-9]', ''
    Certo 'Conectado: {0}, Android {1}' $script:modelo (Tv 'getprop ro.build.version.release')
    $tem = Tv 'pm list features'
    $script:fire = $tem -match 'amazon\.hardware\.fire_tv'   # vale o que o aparelho diz, não a resposta
    if (-not $script:fire -and $tem -notmatch 'android\.software\.leanback') {
        # Algumas caixinhas usam o Android comum. Um celular se denuncia pelo telefone.
        if ($tem -match 'android\.hardware\.telephony\b') { Parar 'Este aparelho não parece ser uma TV. Nada foi mudado.' }
        if (-not (Sim 'Este aparelho não se apresenta como Android TV. Ele é uma caixinha ligada na TV?')) { Parar 'Este aparelho não parece ser uma TV. Nada foi mudado.' }
        Aviso 'Nele, algumas partes podem não funcionar. O DESFAZER volta como era.'
    }
    if (-not (Sim 'É esta a sua TV?')) { Parar 'Então o endereço era de outro aparelho. Nada foi mudado.' }
}

function Inicio-Atual { ((Tv 'cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME') -split "`n")[-1].Trim() }
function Arquivo-Antes { Join-Path $dados "antes-$($script:serie).json" }

function Fechar-Porta {
    Titulo 'Fechar a porta'
    Diz 'A depuração serviu só para instalar. Ligada, outro aparelho do seu Wi-Fi pode tentar mexer na TV.'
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
            Write-Host (T 'Algo inesperado aconteceu. Pode abrir de novo: repetir não estraga nada.') -ForegroundColor Red
            Write-Host "$(T 'Se continuar, mostre esta linha a quem for ajudar:') $_ ($($_.InvocationInfo.ScriptLineNumber))"
        }
    } finally {
        if ($script:programa -and (Test-Path $script:programa)) { Adb kill-server | Out-Null }
    }
}

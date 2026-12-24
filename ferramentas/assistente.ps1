# Instala tudo na TV, com perguntas. Aberto pelo INSTALAR.cmd; com -SoChave, pelo TROCAR-CHAVE.cmd.
param([switch]$SoChave, [string]$Adb)
. (Join-Path $PSScriptRoot 'comum.ps1')

function Guardar-Antes {
    $arquivo = Arquivo-Antes
    if (Test-Path $arquivo) { return }   # a primeira cópia é a que vale
    @{ inicio = Inicio-Atual; assistente = Tv 'settings get secure assistant'; acessibilidade = Tv 'settings get secure enabled_accessibility_services'
       protecao = Tv 'settings get secure screensaver_components' } | ConvertTo-Json | Set-Content -Encoding UTF8 $arquivo
}

function Instalar-Apps {
    Titulo 'Instalar os três apps'
    $nomes = @{ clima = 'Clima'; launcher = 'Tela inicial'; agente = 'Assistente de voz' }
    foreach ($a in 'clima', 'launcher', 'agente') {
        $extra = if ($a -eq 'agente') { @('--force-queryable') } else { @() }   # sem isso, os botões do controle não o enxergam
        $r = Adb -s $script:tv install -r @extra (Join-Path $raiz "prontos\$a.apk")
        if ($r -match 'Success') { Certo $nomes[$a]; continue }
        if ($r -match 'UPDATE_INCOMPATIBLE') { Parar "Já existe outra versão do app $a na TV, feita por outra pessoa. Rode o DESFAZER e depois o INSTALAR." }
        if ($r -match 'VERIFICATION') { Parar "A proteção da TV barrou o app $a. Olhe se há um aviso na TV e responda a ele; depois abra o INSTALAR de novo." }
        if ($r -match 'INSUFFICIENT_STORAGE') { Parar 'A TV está sem espaço. Desinstale um app que você não usa e tente de novo.' }
        Parar "A TV recusou o app $a. Mostre esta linha a quem for ajudar: $(($r -split "`n")[-1])"
    }
}

function Enviar-Aparencia {
    $uri = "content://$LAUNCHER.theme"
    $arquivos = @('config.json') + (Get-ChildItem (Join-Path $raiz 'tema\wallpapers') -File | ForEach-Object { "wallpapers/$($_.Name)" })
    foreach ($f in $arquivos) {
        Adb -s $script:tv push (Join-Path $raiz "tema\$f") /data/local/tmp/tema.tmp | Out-Null
        $r = Tv "content write --uri $uri/$f < /data/local/tmp/tema.tmp; rm -f /data/local/tmp/tema.tmp"
        if ($r -match 'Error|Exception') { Aviso 'Os papéis de parede não entraram. O resto funciona.'; return }
    }
    Tv "am force-stop $LAUNCHER" | Out-Null
    Certo 'Papéis de parede.'
}

function Ligar-Tela {
    Tv "cmd package set-home-activity --user 0 $LAUNCHER/.MainActivity" | Out-Null
    Tv 'input keyevent HOME' | Out-Null
    if ((Inicio-Atual) -like "$LAUNCHER/*") { Certo 'Tela inicial nova.' }
    else {
        Aviso 'A TV não deixou trocar a tela inicial sozinha. Aperte o botão Início (a casinha) no controle.'
        Write-Host '  Se ela perguntar, escolha "Início" e depois "Sempre". Se não perguntar, esta TV só aceita a tela dela:'
        Write-Host '  você ainda pode abrir a tela nova pela lista de apps, com o nome "Início".'
    }
}

function Ligar-Botoes {
    Write-Host ''
    Write-Host 'Os timers e a troca de função dos botões usam a "Acessibilidade" da TV. Com ela, o launcher recebe os'
    Write-Host 'toques do controle e percebe qual app abriu. Isso fica só na TV: o launcher não tem acesso à internet.'
    if (-not (Sim 'Posso ligar?')) { Aviso 'Desligado. Dá para ligar depois abrindo o INSTALAR de novo.'; return }
    $lista = Tv 'settings get secure enabled_accessibility_services'
    if ($lista -eq 'null') { $lista = '' }
    if (($lista -split ':') -notcontains $BOTOES) { $lista = (@($lista -split ':') + $BOTOES | Where-Object { $_ }) -join ':' }
    Tv "settings put secure enabled_accessibility_services $lista; settings put secure accessibility_enabled 1" | Out-Null
    Start-Sleep -Seconds 2
    if ((Tv 'settings get secure enabled_accessibility_services') -like "*$BOTOES*") { Certo 'Botões e timers.' }
    else { Aviso 'A TV não deixou. Ligue nela: Configurações > Sistema > Acessibilidade > "Botões do controle".' }
}

function Enviar-Chave {
    Titulo 'Chave gratuita do assistente de voz'
    Write-Host 'O assistente usa o Gemini, do Google. A chave é uma senha gratuita que você cria com a sua conta Google.'
    Write-Host 'Não coloque cartão nem ative faturamento. Volume, abrir apps, timers e bilhetes funcionam mesmo sem a chave.'
    if (-not (Sim 'Quer colocar a chave agora?')) { Aviso 'Sem problema: quando quiser, abra o TROCAR-CHAVE.'; return }
    Write-Host '  1. Vou abrir o site do Google. Entre com a sua conta e aceite os termos, se concordar.'
    Write-Host '  2. Clique em "Criar chave de API" (Create API key) e copie a chave.'
    Write-Host '  3. Volte para esta janela, clique nela com o botão direito para colar e aperte Enter.'
    Write-Host '     A chave aparece como ***. Ela é criptografada aqui e não fica guardada no PC.'
    if (-not $Adb) { Start-Process 'https://aistudio.google.com/apikey' }
    $out = Tv "am broadcast -n $AGENTE/.SetupReceiver -a $AGENTE.PUBLICA"
    if ($out -notmatch 'data="([A-Za-z0-9+/=]+):([A-Za-z0-9+/=]+)"') { Aviso 'O assistente não respondeu na TV. Abra o TROCAR-CHAVE daqui a pouco.'; return }
    $p = New-Object System.Security.Cryptography.RSAParameters
    $p.Modulus = [Convert]::FromBase64String($Matches[1]); $p.Exponent = [Convert]::FromBase64String($Matches[2])
    $rsa = New-Object System.Security.Cryptography.RSACryptoServiceProvider
    $rsa.ImportParameters($p)
    while ($true) {
        $segura = Read-Host 'Cole a chave e aperte Enter (ou só Enter para deixar para depois)' -AsSecureString
        if ($segura.Length -eq 0) { Aviso 'Sem chave por enquanto. Quando quiser, abra o TROCAR-CHAVE.'; return }
        $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura)
        try {
            $clara = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr).Trim()
            $boa = $clara -match '^(AIza|AQ\.)[A-Za-z0-9._-]{16,190}$'
            if ($boa) { $caixa = [Convert]::ToBase64String($rsa.Encrypt([Text.Encoding]::UTF8.GetBytes($clara), $true)) }
        } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr); $clara = $null }
        if (-not $boa) { Aviso 'Isso não parece a chave inteira. Ela começa com AIza ou AQ. Copie de novo no site.'; continue }
        $out = Tv "am broadcast -n $AGENTE/.SetupReceiver -a $AGENTE.CHAVE --es dados '$caixa'"
        if ($out -notmatch 'GUARDADA') { Aviso 'A TV não guardou a chave. Tente de novo.'; continue }
        if ($out -match 'NAO_ACEITA') { Aviso 'Guardada, mas o Google ainda não aceitou. Se a chave é nova, espere um minuto; senão, copie de novo.' }
        else { Certo 'Chave guardada na TV e aceita pelo Google.' }
        return
    }
}

function Ligar-Voz {
    Write-Host ''
    Write-Host 'O assistente novo pode ficar no lugar do Google Assistente no botão do microfone.'
    if (-not (Sim 'Trocar?')) { Aviso 'O Google Assistente continua no botão do microfone.'; return }
    Tv "cmd role add-role-holder --user 0 android.app.role.ASSISTANT $AGENTE" | Out-Null
    Start-Sleep -Seconds 1
    if ((Tv 'settings get secure assistant') -like "$AGENTE/*") { Certo 'Assistente no botão do microfone. Na primeira vez, a TV pede para usar o microfone: escolha permitir.' }
    else { Aviso 'Esta TV não deixou trocar. Você ainda pode abrir o Agente pela lista de apps.' }
}

Rodar {
    Write-Host ''
    if ($SoChave) { Write-Host 'Trocar a chave do assistente de voz. Leva uns 3 minutos.' }
    else {
        Write-Host 'Vou colocar na sua TV uma tela inicial nova, o clima e um assistente de voz.'
        Write-Host 'Nada que já existe nela é apagado, e o DESFAZER volta como era. Deixe a TV ligada e o controle na mão.'
        foreach ($a in 'clima', 'launcher', 'agente') { if (-not (Test-Path (Join-Path $raiz "prontos\$a.apk"))) { Parar 'Falta um arquivo na pasta "prontos". Baixe o projeto de novo e extraia tudo.' } }
    }
    Preparar-Adb $Adb
    Conectar
    if ($script:sdk -lt 30) { Parar 'Esta TV tem um Android mais antigo que o 11, e o assistente não funciona nela. Nada foi mudado.' }
    if ($SoChave) {
        if ((Tv "pm path $AGENTE") -notmatch 'package:') { Parar 'O assistente ainda não está nesta TV. Abra o INSTALAR.' }
        Enviar-Chave; Fechar-Porta; return
    }
    Guardar-Antes
    $nova = (Tv "pm path $LAUNCHER") -notmatch 'package:'
    Instalar-Apps
    if ($nova) { Enviar-Aparencia }   # numa TV que já tem o launcher, apagaria os ajustes da pessoa
    Titulo 'Ligar tudo'
    Ligar-Tela
    Ligar-Botoes
    Ligar-Voz
    Enviar-Chave
    Fechar-Porta
    Titulo 'Pronto'
    Write-Host '  - Abra o app Clima na TV e escolha a sua cidade.'
    Write-Host '  - Aperte o botão do microfone, permita o uso e diga: "aumenta o volume".'
    Write-Host '  - Para personalizar, use "Configurações do launcher", no alto da tela inicial.'
    Write-Host '  - Mudou de ideia? Abra o DESFAZER.'
}

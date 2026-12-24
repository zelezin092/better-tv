# Instala tudo na TV, com perguntas. Aberto pelo INSTALAR.cmd; com -SoChave, pelo TROCAR-CHAVE.cmd.
param([switch]$SoChave, [string]$Adb, [switch]$Ingles)
. (Join-Path $PSScriptRoot 'comum.ps1')

function Guardar-Antes {
    $arquivo = Arquivo-Antes
    if (Test-Path $arquivo) { return }   # a primeira cópia é a que vale
    @{ inicio = Inicio-Atual; assistente = Tv 'settings get secure assistant'; acessibilidade = Tv 'settings get secure enabled_accessibility_services'
       protecao = Tv 'settings get secure screensaver_components' } | ConvertTo-Json | Set-Content -Encoding UTF8 $arquivo
}

function Instalar-Apps {
    Titulo 'Instalar os apps'
    $nomes = @{ clima = 'Clima'; launcher = 'Tela inicial'; agente = 'Assistente de voz' }
    foreach ($a in $script:apps) {
        $extra = @(if ($a -eq 'agente' -and $script:sdk -ge 30) { '--force-queryable' })   # sem isso, os botões do controle não o enxergam; o @() de fora impede que vire letras soltas
        $r = Adb -s $script:tv install -r @extra (Join-Path $raiz "prontos\$a.apk")
        if ($r -match 'Success') { Certo $nomes[$a]; continue }
        if ($r -match 'UPDATE_INCOMPATIBLE') { Parar 'Já existe outra versão do app {0} na TV, feita por outra pessoa. Rode o DESFAZER e depois o INSTALAR.' (T $nomes[$a]) }
        if ($r -match 'VERIFICATION') { Parar 'A proteção da TV barrou o app {0}. Olhe se há um aviso na TV e responda a ele; depois abra o INSTALAR de novo.' (T $nomes[$a]) }
        if ($r -match 'INSUFFICIENT_STORAGE') { Parar 'A TV está sem espaço. Desinstale um app que você não usa e tente de novo.' }
        Parar 'A TV recusou o app {0}. Mostre esta linha a quem for ajudar: {1}' (T $nomes[$a]) ($r -split "`n")[-1]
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

# O Fire TV não deixa trocar a tela inicial. O que dá para fazer é abrir a nova logo depois que a da Amazon aparece.
function Ligar-TelaFire {
    Diz 'O Fire TV sempre abre a tela da Amazon no botão Início. A "Acessibilidade" pode abrir a tela nova logo em seguida.'
    Diz 'Ela também serve para os timers e para a função dos botões. Isso fica só na TV: o launcher não tem acesso à internet.'
    if (-not (Sim 'Posso ligar?')) { Aviso 'Desligado. Abra a tela nova pela lista de apps, com o nome "Início".'; return }
    Ligar-Acessibilidade $CASINHA, $BOTOES
    Tv "am start -n $LAUNCHER/.MainActivity" | Out-Null
    Write-Host ''
    Diz 'Agora teste no controle: abra um app qualquer e aperte o botão Início (a casinha).'
    if (Sim 'Apareceu a tela nova, mesmo que a da Amazon pisque antes?') { Certo 'Tela inicial nova. Uma atualização da Amazon pode desligar isso; se acontecer, abra o INSTALAR de novo.' }
    else { Aviso 'Este Fire TV não deixou. Abra a tela nova pela lista de apps, com o nome "Início". O resto funciona.' }
}

function Ligar-Acessibilidade([string[]]$servicos) {
    $lista = Tv 'settings get secure enabled_accessibility_services'
    if ($lista -eq 'null') { $lista = '' }
    $lista = (@($lista -split ':') + $servicos | Where-Object { $_ } | Select-Object -Unique) -join ':'
    Tv "settings put secure enabled_accessibility_services '$lista'; settings put secure accessibility_enabled 1" | Out-Null
    Start-Sleep -Seconds 2
}

function Ligar-Tela {
    Tv "cmd package set-home-activity --user 0 $LAUNCHER/.MainActivity" | Out-Null
    Tv 'input keyevent HOME' | Out-Null
    if ((Inicio-Atual) -like "$LAUNCHER/*") { Certo 'Tela inicial nova.' }
    else {
        Aviso 'A TV não deixou trocar a tela inicial sozinha. Aperte o botão Início (a casinha) no controle.'
        Diz '  Se ela perguntar, escolha "Início" e depois "Sempre". Se não perguntar, esta TV só aceita a tela dela:'
        Diz '  você ainda pode abrir a tela nova pela lista de apps, com o nome "Início".'
    }
}

function Ligar-Botoes {
    Write-Host ''
    Diz 'Os timers e a troca de função dos botões usam a "Acessibilidade" da TV. Com ela, o launcher recebe os'
    Diz 'toques do controle e percebe qual app abriu. Isso fica só na TV: o launcher não tem acesso à internet.'
    if (-not (Sim 'Posso ligar?')) { Aviso 'Desligado. Dá para ligar depois abrindo o INSTALAR de novo.'; return }
    Ligar-Acessibilidade $BOTOES
    if ((Tv 'settings get secure enabled_accessibility_services') -like "*$BOTOES*") { Certo 'Botões e timers.' }
    else { Aviso 'A TV não deixou. Ligue nela: Configurações > Sistema > Acessibilidade > "Botões do controle".' }
}

# Id que o assistente conhece, nome, página onde a chave é criada, começo da chave e quanto custa.
$EMPRESAS = @(
    @('gemini', 'Gemini, do Google', 'https://aistudio.google.com/apikey', '(AIza|AQ\.)', 'grátis, com limites'),
    @('nvidia', 'NVIDIA', 'https://build.nvidia.com/settings/api-keys', 'nvapi-', 'grátis, com limites'),
    @('groq', 'Groq', 'https://console.groq.com/keys', 'gsk_', 'grátis, com limites'),
    @('openrouter', 'OpenRouter', 'https://openrouter.ai/settings/keys', 'sk-or-', 'grátis, com limites'),
    @('cerebras', 'Cerebras', 'https://cloud.cerebras.ai', 'csk-', 'paga'),
    @('mistral', 'Mistral', 'https://console.mistral.ai/api-keys', '', 'paga'),
    @('openai', 'OpenAI', 'https://platform.openai.com/api-keys', 'sk-(?!or-|ant-)', 'paga'),
    @('deepseek', 'DeepSeek', 'https://platform.deepseek.com/api_keys', 'sk-(?!or-|ant-|proj-)', 'paga'),
    @('xai', 'xAI', 'https://console.x.ai', 'xai-', 'paga')
)

function Enviar-Chave {
    Titulo 'Chave do assistente de voz'
    Diz 'A chave é uma senha que deixa o assistente usar a inteligência artificial de uma empresa. Há opções grátis.'
    Diz 'Nas grátis, não coloque cartão nem ative faturamento. Volume, abrir apps, timers e bilhetes funcionam mesmo sem a chave.'
    if (-not (Sim 'Quer colocar a chave agora?')) { Aviso 'Sem problema: quando quiser, abra o TROCAR-CHAVE.'; return }
    Write-Host ''
    Diz 'De qual empresa? Na dúvida, escolha 1.'
    for ($i = 0; $i -lt $EMPRESAS.Count; $i++) { Write-Host "  $($i + 1) = $(T $EMPRESAS[$i][1]) ($(T $EMPRESAS[$i][4]))" }
    do { $qual = Perguntar 'Digite o número da empresa' } until ($qual -match '^[1-9]$')
    $id, $nome, $site, $comeco, $custo = $EMPRESAS[[int]$qual - 1]
    if ($custo -eq 'paga') { Aviso 'Esta empresa cobra pelo uso. Veja o preço no site dela e, se der, coloque um limite de gasto.' }
    Diz '  1. Vou abrir o site da empresa. Entre com a sua conta e aceite os termos, se concordar.'
    Diz '  2. Clique em "Criar chave de API" (Create API key) e copie a chave.'
    Diz '  3. Volte para esta janela, clique nela com o botão direito para colar e aperte Enter.'
    Diz '     A chave aparece como ***. Ela é criptografada aqui e não fica guardada no PC.'
    Write-Host "     $site"
    if (-not $Adb) { Start-Process $site }
    $out = Tv "am broadcast -n $AGENTE/.SetupReceiver -a $AGENTE.PUBLICA"
    if ($out -notmatch 'data="([A-Za-z0-9+/=]+):([A-Za-z0-9+/=]+)"') { Aviso 'O assistente não respondeu na TV. Abra o TROCAR-CHAVE daqui a pouco.'; return }
    $p = New-Object System.Security.Cryptography.RSAParameters
    $p.Modulus = [Convert]::FromBase64String($Matches[1]); $p.Exponent = [Convert]::FromBase64String($Matches[2])
    $rsa = New-Object System.Security.Cryptography.RSACryptoServiceProvider
    $rsa.ImportParameters($p)
    while ($true) {
        $segura = Read-Host (T 'Cole a chave e aperte Enter (ou só Enter para deixar para depois)') -AsSecureString
        if ($segura.Length -eq 0) { Aviso 'Sem chave por enquanto. Quando quiser, abra o TROCAR-CHAVE.'; return }
        $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura)
        try {
            $clara = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr).Trim()
            $boa = $clara -cmatch "^$comeco[A-Za-z0-9._-]{16,190}`$"
            if ($boa) { $caixa = [Convert]::ToBase64String($rsa.Encrypt([Text.Encoding]::UTF8.GetBytes($clara), $true)) }
        } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr); $clara = $null }
        if (-not $boa) { Aviso 'Isso não parece a chave inteira da {0}. Copie de novo no site.' (T $nome); continue }
        $out = Tv "am broadcast -n $AGENTE/.SetupReceiver -a $AGENTE.CHAVE --es empresa $id --es dados '$caixa'"
        if ($out -notmatch 'GUARDADA') { Aviso 'A TV não guardou a chave. Se o assistente dela for antigo, abra o INSTALAR para atualizar.'; continue }
        if ($out -match 'NAO_ACEITA') { Aviso 'Guardada, mas {0} ainda não aceitou. Se a chave é nova, espere um minuto; senão, copie de novo.' (T $nome) }
        else { Certo 'Chave guardada na TV e aceita: {0}.' (T $nome) }
        return
    }
}

function Ligar-Voz {
    Write-Host ''
    if ($script:fire) {
        Diz 'No Fire TV, o microfone do controle é só da Alexa. Abra o Agente pela lista de apps e escreva a pergunta.'
        return
    }
    if ($script:sdk -lt 29) { Diz 'Neste Android, o botão do microfone continua com o assistente dele. Abra o Agente pela lista de apps.'; return }
    Diz 'O assistente novo pode ficar no lugar do Google Assistente no botão do microfone.'
    if (-not (Sim 'Trocar?')) { Aviso 'O Google Assistente continua no botão do microfone.'; return }
    Tv "cmd role add-role-holder --user 0 android.app.role.ASSISTANT $AGENTE" | Out-Null
    Start-Sleep -Seconds 1
    if ((Tv 'settings get secure assistant') -like "$AGENTE/*") { $script:voz = $true; Certo 'Assistente no botão do microfone. Na primeira vez, a TV pede para usar o microfone: escolha permitir.' }
    else { Aviso 'Esta TV não deixou trocar. Você ainda pode abrir o Agente pela lista de apps.' }
}

Rodar {
    Write-Host ''
    if ($SoChave) { Diz 'Trocar a chave do assistente de voz. Leva uns 3 minutos.' }
    else {
        Diz 'Vou colocar na sua TV uma tela inicial nova, o clima e um assistente de voz.'
        Diz 'Nada que já existe nela é apagado, e o DESFAZER volta como era. Deixe a TV ligada e o controle na mão.'
        foreach ($a in 'clima', 'launcher', 'agente') { if (-not (Test-Path (Join-Path $raiz "prontos\$a.apk"))) { Parar 'Falta um arquivo na pasta "prontos". Baixe o projeto de novo e extraia tudo.' } }
    }
    Preparar-Adb $Adb
    Conectar
    if ($script:sdk -lt 26) { Parar 'Esta TV tem um Android mais antigo que o 8, e os apps não funcionam nela. Nada foi mudado.' }
    if ($SoChave) {
        if ((Tv "pm path $AGENTE") -notmatch 'package:') { Parar 'O assistente ainda não está nesta TV. Abra o INSTALAR.' }
        Enviar-Chave; Fechar-Porta; return
    }
    $script:apps = @('clima', 'launcher')
    if ($script:sdk -ge 28) { $script:apps += 'agente' }
    else { Aviso 'Este Android é mais antigo que o 9. Vou colocar a tela inicial e o clima; o assistente não funciona nele.' }
    Guardar-Antes
    $nova = (Tv "pm path $LAUNCHER") -notmatch 'package:'
    Instalar-Apps
    if ($nova) { Enviar-Aparencia }   # numa TV que já tem o launcher, apagaria os ajustes da pessoa
    Titulo 'Ligar tudo'
    if ($script:fire) { Ligar-TelaFire } else { Ligar-Tela; Ligar-Botoes }
    if ($script:apps -contains 'agente') { Ligar-Voz; Enviar-Chave }
    Fechar-Porta
    Titulo 'Pronto'
    Diz '  - Abra o app Clima na TV e escolha a sua cidade.'
    if ($script:fire) { Diz '  - Abra o app Agente, escolha Escrever e peça: "abre o YouTube".' }
    elseif ($script:voz) { Diz '  - Aperte o botão do microfone, permita o uso e diga: "aumenta o volume".' }
    elseif ($script:apps -contains 'agente') { Diz '  - Abra o app Agente pela lista de apps e peça: "aumenta o volume".' }
    Diz '  - Para personalizar, use "Configurações do launcher", no alto da tela inicial.'
    Diz '  - Mudou de ideia? Abra o DESFAZER.'
}

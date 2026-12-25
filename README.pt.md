<h1 align="center">better-tv</h1>

<p align="center"><b>Uma tela inicial bonita, clima e um assistente de voz para o seu TV stick com Android.</b><br>
Sem root e com um instalador que faz perguntas simples.</p>

<p align="center"><a href="README.md">English</a> · <a href="README.fr.md">Français</a> · <b>Português</b> · <a href="README.es.md">Español</a></p>

<p align="center">
<a href="#funciona-no-meu-aparelho">Funciona no meu?</a> ·
<a href="#instalar">Instalar</a> ·
<a href="#o-que-ele-faz">O que ele faz</a> ·
<a href="#dúvidas-comuns">Dúvidas</a> ·
<a href="#privacidade">Privacidade</a> ·
<a href="#limites">Limites</a> ·
<a href="CHANGELOG.md">Novidades</a> ·
<a href="https://github.com/zelezin092/better-tv/releases">Downloads</a>
</p>

![better-tv na TV: a tela inicial, uma pergunta ao assistente e as janelas para Paris, Nova York e Tóquio](images/demo.webp)

> [!IMPORTANT]
> **Este projeto é vibecoded.** O assistente, o instalador, esta página e as mudanças nos outros dois apps foram escritos por
> inteligência artificial, o Claude Code.
>
> - Foi testado em **um único aparelho**: Xiaomi TV Stick 4K de 1ª geração, com Android 11.
> - Os três apps foram abertos e conferidos nessa TV. O **instalador** do Windows também rodou nela, mas só por cima dos apps que
>   já estavam lá. A primeira instalação em uma TV limpa, o Mac, o Linux e o Fire TV só foram testados com aparelhos simulados.
> - Pode ter erros. **Use por sua conta e risco.**
> - Não gostou? O arquivo **`UNDO`** tira os apps e devolve a tela e o assistente de antes.

## Funciona no meu aparelho?

| Aparelho | Funciona? | O que esperar |
|---|---|---|
| **Xiaomi TV Stick 4K, 1ª geração** (Android 11) | ✅ Testado | Tudo |
| Outros com **Android TV ou Google TV, Android 9 ou mais novo**. Exemplos: Mi TV Stick, Chromecast com Google TV, onn, Realme, TCL | 🟡 Deve funcionar, não testado | Tudo, mas alguns com Google TV não deixam trocar a tela inicial. No Android 9, o assistente abre pela lista de apps, e não pelo botão do microfone |
| Android TV com **Android 8** | 🟡 Deve funcionar em parte, não testado | Só tela inicial e clima, sem assistente |
| **Fire TV com Fire OS 7 ou 8** | 🟡 Deve funcionar em parte, não testado | Tela inicial, clima e assistente com pergunta **escrita**. Veja [os limites do Fire TV](#fire-tv) |
| Caixinhas com Android comum, sem Android TV | 🟡 Talvez, em parte | O instalador pergunta antes de continuar |
| Fire TV com **Fire OS 6 ou mais antigo** | ❌ Não | O Android dele é antigo demais |
| Fire TV com **Vega OS**: Fire TV Stick 4K Select (2025) e Fire TV Stick HD (2026) | ❌ Não | Não roda apps de Android. A versão do software começa com 1 |
| Roku, Apple TV, TVs Samsung (Tizen) e LG (webOS) | ❌ Não | Não usam Android |

**Como ver a versão:** na TV, abra **Configurações → Sistema → Sobre**. Em alguns aparelhos é **Configurações → Preferências do
dispositivo → Sobre**. No Fire TV é **Configurações → Minha Fire TV → Sobre**.

Usou em outro aparelho? [Conte se funcionou](https://github.com/zelezin092/better-tv/issues/new/choose). Isso ajuda muito.

## Instalar

Leva uns 15 minutos. Não precisa saber programar nem usar cabo. Você vai precisar de:

- um **PC**. Os passos mostram o Windows; no Mac e no Linux só muda [o jeito de abrir](#mac-e-linux);
- o **controle da TV**;
- o PC e a TV **no mesmo Wi-Fi**.

As imagens são ilustrações com números de exemplo. Na sua TV, os nomes podem mudar um pouco.

### 1. Baixe no PC

No alto da [página do projeto](https://github.com/zelezin092/better-tv), clique no botão verde **Code** e depois em **Download ZIP**. As versões
anteriores ficam na [página de downloads](https://github.com/zelezin092/better-tv/releases).

![Página do projeto: primeiro clique em Code, segundo clique em Download ZIP](images/install/pt/1-download.jpg)

### 2. Extraia e abra o INSTALL

1. Clique com o botão direito no arquivo baixado e escolha **Extrair tudo**.
2. Abra a pasta que apareceu. Se dentro dela houver outra pasta com o mesmo nome, abra essa também.
3. Dê dois cliques em **INSTALL**.

![Extrair o ZIP com o botão direito e abrir o INSTALL com dois cliques](images/install/pt/2-extract.jpg)

O Windows pode mostrar um aviso azul, porque o arquivo veio da internet. Se você confia no projeto, clique em **Mais informações** e
depois em **Executar assim mesmo**.

![Aviso do Windows: clicar em Mais informações e em Executar assim mesmo](images/install/pt/2-windows-warning.jpg)

### 3. Responda às duas primeiras perguntas

Abre uma janela preta com texto. É normal. Para responder, digite **S** (sim) ou **N** (não) e aperte **Enter**.

1. **Posso baixar agora?** É um programa gratuito do Google, de uns 8 MB, que faz o PC conversar com a TV. Digite **S**. Só aparece na primeira vez.
2. **O aparelho é um Fire TV, da Amazon?** Digite **S** se for. Para qualquer outro, digite **N**.

![Janela do instalador perguntando se o aparelho é um Fire TV](images/install/pt/3-is-it-fire-tv.jpg)

Daqui em diante, siga só o caminho do seu aparelho:

| Caminho | Para quem |
|---|---|
| **A** | Android TV ou Google TV que tem a opção **Depuração por Wi-Fi** |
| **B** | Android TV ou Google TV que só tem **Depuração USB** |
| **C** | Fire TV |

Não sabe se é A ou B? Você descobre no próximo passo.

### 4. Na TV, ligue a depuração

"Depuração" é a permissão que deixa o PC instalar apps na TV. Ela vem escondida. No fim, o instalador oferece desligar.

#### Caminhos A e B: Android TV e Google TV

1. Abra **Configurações → Sistema → Sobre**.
2. Desça até **Versão do SO do Android TV** (ou **Build**, ou **Número da versão**) e aperte OK **7 vezes seguidas**.

![Tela Sobre da TV: apertar OK sete vezes na versão do sistema](images/install/pt/4-developer-mode.jpg)

3. Aperte **Voltar** uma vez e entre em **Opções do desenvolvedor**.
4. Desça na lista e veja qual opção a sua TV tem. No PC, digite **1** ou **2**. Se aparecerem as duas, escolha **1**.

![Opções do desenvolvedor: com Depuração por Wi-Fi digite 1, só com Depuração USB digite 2](images/install/pt/4-which-option.jpg)

#### Caminho C: Fire TV

1. Abra **Configurações → Minha Fire TV → Sobre**.
2. Olhe a **Versão do software**. Se disser **Vega OS** ou começar com **1**, pare aqui: esse modelo não aceita apps de Android.
3. No primeiro item da lista, o nome do aparelho, aperte o botão do meio **7 vezes**.
4. Aperte **Voltar**, entre em **Opções do desenvolvedor** e ligue **Depuração ADB**.

![Fire TV: apertar sete vezes no nome do aparelho e ligar a Depuração ADB](images/install/pt/4-fire-tv.jpg)

### 5. Conecte o PC à TV

#### Caminho A: você digitou 1

1. Na TV, entre em **Depuração por Wi-Fi** e ligue a chavinha.
2. Escolha **Parear o dispositivo com um código de pareamento** e deixe essa tela aberta.

![Tela Depuração por Wi-Fi: ligar a chavinha e abrir o código de pareamento](images/install/pt/5-wireless-debugging.jpg)

3. No PC, digite o **Endereço IP e porta**, com os dois pontos. Depois digite o **código de 6 números**.

![Digitar no PC o endereço e o código que aparecem na TV](images/install/pt/5-code.jpg)

Se o PC pedir **outro endereço**, aperte Voltar uma vez na TV e digite o que aparece na tela **Depuração por Wi-Fi**. O final é
diferente do primeiro.

#### Caminho B: você digitou 2

1. Na TV, ligue **Depuração USB**. Não precisa de cabo.
2. Veja o endereço IP da TV em **Configurações → Rede e Internet → (o seu Wi-Fi)** e digite no PC.
3. Olhe para a TV: marque **Sempre permitir** e escolha **Permitir**.

![Digitar o endereço IP no PC e escolher Permitir na TV](images/install/pt/5-permission.jpg)

#### Caminho C: Fire TV

1. Veja o endereço IP em **Configurações → Minha Fire TV → Sobre → Rede** e digite no PC.
2. Olhe para a TV: marque **Sempre permitir** e escolha **OK**.

![Fire TV: endereço IP na tela Rede, digitado no PC, e a permissão na TV](images/install/pt/5-fire-tv.jpg)

### 6. Responda às perguntas

Confira se o nome que aparece é o do seu aparelho. O instalador coloca os apps e pergunta antes de ligar cada coisa.

#### Caminhos A e B: Android TV e Google TV

![Perguntas do instalador: confirmar a TV, ligar os botões e trocar o assistente](images/install/pt/6-questions.jpg)

Se a TV perguntar qual tela inicial usar, escolha **Início** e depois **Sempre**.

Algumas perguntas dependem do Android: a de trocar o assistente só aparece do Android 10 em diante.

#### Caminho C: Fire TV

O instalador pede um teste: abra um app qualquer na TV e aperte o botão **Início** (a casinha). A tela da Amazon aparece primeiro, e a nova
tenta abrir logo depois. No PC, responda se ela apareceu.

![Fire TV: apertar o botão Início e responder se a tela nova apareceu](images/install/pt/6-fire-tv.jpg)

Não apareceu? Digite **N**. Abra a tela nova pela lista de apps, com o nome **Início**. O resto funciona.

### 7. Coloque a chave do assistente (opcional)

**Android 8?** Este passo não aparece, porque o assistente não funciona nele. Vá para o passo 8.

A chave é uma senha que deixa o assistente usar a inteligência artificial de uma empresa. **Na dúvida, escolha 1, o Gemini, do Google: é grátis.**
Veja [as outras empresas](#outras-empresas-de-ia).

1. Digite o número da empresa. O instalador abre o site dela. Para o Gemini, é <https://aistudio.google.com/apikey>. Entre com a sua conta.
2. Clique em **Criar chave de API** e copie a chave. **Não coloque cartão nem ative faturamento.**
3. Volte para a janela do instalador, clique nela com o botão direito do mouse para colar (no Mac e no Linux, cole do jeito de sempre) e aperte
   **Enter**.

![Criar a chave no site do Google e colar na janela do instalador](images/install/pt/7-key.jpg)

Não quer agora? Digite **N**. Volume, abrir apps, timers e bilhetes funcionam sem a chave. Para colocar depois, abra o `CHANGE-KEY`.

### 8. Feche a porta e aproveite

O instalador oferece desligar a depuração. Responda **S**: ela só serve para instalar.

![O instalador desliga a depuração e mostra Pronto](images/install/pt/8-close.jpg)

Aperte o botão **Início** do controle. A sua TV deve ficar parecida com esta:

![Tela inicial pronta, com relógio, agenda e apps](images/pt/home.jpg)

Agora:

- Abra o app **Clima** e confira a cidade. Ela é descoberta pelo endereço da sua internet e pode ser uma vizinha: **Trocar cidade** corrige.
- **Trocou o assistente?** Aperte o botão do microfone, permita o uso e diga "aumenta o volume".
- **Android 9, ou não trocou?** Abra o app **Agente** pela lista de apps e peça a mesma coisa.
- **Fire TV?** Abra o app **Agente**, escolha **Escrever** e peça "abre o YouTube".
- Faltou algum app na tela nova? Aperte o botão de quadradinhos, no alto, e adicione. É comum em Fire TV e em caixinhas.
- Para mudar a língua ou a aparência, abra **Configurações do launcher**, no alto da tela. "Launcher" é o nome técnico da tela inicial.

Se algo falhar no meio, abra o `INSTALL` de novo. Repetir não estraga nada.

### Os quatro arquivos

| Arquivo | Para que serve |
|---|---|
| `INSTALL` | Coloca tudo na TV |
| `CHANGE-KEY` | Coloca ou troca a chave do assistente, ou muda de empresa |
| `PHOTOS` | Manda as suas imagens para a TV, para o papel de parede e a proteção de tela, ou apaga as que estão lá |
| `UNDO` | Tira tudo e devolve a tela e o assistente de antes |

O instalador fala português, inglês, espanhol ou francês, conforme a língua do computador. No Mac e no Linux, os arquivos terminam em `.sh`.

**Saiu versão nova?** Baixe o projeto de novo, copie a subpasta `data` da pasta antiga para a nova e abra o `INSTALL`. As configurações, os bilhetes e
a chave continuam na TV. A tela inicial avisa quando há versão nova.

Guarde a pasta do projeto no PC. A subpasta `data`, criada pelo instalador, lembra como a sua TV era antes. Não mande essa subpasta para
ninguém.

### O que o instalador faz na TV

- Instala os apps: tela inicial, clima e assistente. **Não apaga nem desativa nada** que já existe.
- Coloca a tela nova no botão **Início**, se a TV deixar. No Fire TV, pergunta antes.
- Pergunta antes de ligar os botões do controle, trocar o assistente e desligar a depuração.
- Baixa no PC um programa do Google (`platform-tools`), se você autorizar. Ele fica só na pasta do projeto.

### Mac e Linux

As perguntas e os passos na TV são os mesmos. Só muda o jeito de abrir os arquivos:

1. Baixe o ZIP e extraia.
2. Abra o **Terminal**, digite `cd ` com um espaço no fim, arraste a pasta do projeto para a janela e aperte **Enter**.
3. Digite isto e aperte **Enter**:

```sh
bash INSTALL.sh
```

Para mandar fotos, use `bash PHOTOS.sh`. Para trocar a chave, use `bash CHANGE-KEY.sh`; para desfazer, `bash UNDO.sh`. Se você já tem o `adb` do Google, ele é usado. Se não, o instalador
oferece baixar. Num computador Linux com processador ARM, instale antes o pacote `adb` do seu sistema.

## O que ele faz

### Tela inicial

- Painel embaixo do relógio: clima, maré, agenda, feriados, cotação de moedas, notícias e bilhetes. As notícias podem ser da **sua cidade**, e os feriados e a moeda são os do seu país.
- Você escolhe o que cada botão do controle faz. Desligar, volume, setas e OK não mudam.
- Proteção de tela com 18 cenas. Sete são janelas para uma cidade: **Recife, São Paulo, Nova York, Toronto, Paris, Londres e Tóquio**. Elas seguem a hora da
  sua TV, a lua e a chuva lá fora. O relógio tem quatro estilos: Clássico, Empilhado, De ponteiros e De placas.
- Fogos de artifício pelas setas do controle e contagem regressiva para o Ano-Novo.
- Um aquário em que os peixes vêm quando o OK solta comida, e um jogo da cobrinha para jogar com as setas.
- As suas próprias imagens no papel de parede e na proteção de tela. Abra o `PHOTOS` no computador; depois escolha **Minhas fotos** em **Configurações do
  launcher → Papel de parede**. Cabem 200.

![Janelas para Paris, Nova York e Tóquio](images/city-windows.jpg)

| | |
|---|---|
| ![Proteção de tela Janela do Recife, à noite](images/pt/window-on-recife.jpg) | ![Fogos de artifício com a frase Feliz 2027](images/pt/new-year.jpg) |
| ![Ajustes do painel do relógio](images/pt/clock-panel.jpg) | ![Ajustes da proteção de tela](images/pt/screensaver.jpg) |

### Assistente

Na TV, o app se chama **Agente**. Fale pelo botão do microfone. No Fire TV, e em aparelhos onde o microfone não pode ser usado, o botão **Falar** vira **Escrever**
e você digita.

| Peça | O que acontece | Precisa da chave? |
|---|---|---|
| "aumenta o volume", "abre o YouTube" | Faz na hora, sem usar IA | Não |
| "me avisa em 12 minutos", "desliga a TV em meia hora" | Timer por cima de qualquer app | Não |
| "que horas são", "como está o tempo", "quanto é 12 vezes 8" | Resposta na hora, sem usar IA. O clima vem do app Clima | Não |
| "anota comprar café" | Bilhete na tela inicial | Não |
| "proteção de tela Tóquio", "próximo papel de parede", "dá comida aos peixes" | A aparência da TV muda na hora, sem IA | Não |
| "canal da sorte" | Uma busca surpresa no YouTube | Não |
| "desafio sobre futebol" | Jogo de perguntas para dois times | Sim |
| "conta uma história sobre uma jangada" | História narrada no escuro | Sim |
| qualquer outra pergunta | Resposta da IA escolhida, com pesquisa de notícias se precisar | Sim |

| | |
|---|---|
| ![Jogo de perguntas para dois times](images/pt/quiz.jpg) | ![Fim da história: o assistente pergunta se deve desligar a TV](images/pt/story.jpg) |

### Outras empresas de IA

O assistente vem pronto para o Gemini e aceita chaves de outras empresas. Abra o `CHANGE-KEY`, escolha a empresa e cole a chave dela. As
chaves ficam guardadas juntas: para trocar entre elas, abra o app **Agente** e use **Configurações → Empresa da IA**.

| Empresa | Custo | Onde criar a chave |
|---|---|---|
| **Gemini, do Google** (recomendada) | Grátis, com limites | <https://aistudio.google.com/apikey> |
| NVIDIA | Grátis, com limites | <https://build.nvidia.com/settings/api-keys> |
| Groq | Grátis, com limites | <https://console.groq.com/keys> |
| OpenRouter | Só os modelos grátis aparecem na TV | <https://openrouter.ai/settings/keys> |
| Cerebras | Paga; dá um crédito inicial | <https://cloud.cerebras.ai> |
| Mistral | Paga | <https://console.mistral.ai/api-keys> |
| OpenAI | Paga | <https://platform.openai.com/api-keys> |
| DeepSeek | Paga | <https://platform.deepseek.com/api_keys> |
| xAI | Paga | <https://console.x.ai> |

Conferido em dezembro de 2026; preços e limites mudam, então veja o site de cada uma. **Só o Gemini foi usado de verdade.** As outras passaram em
testes com respostas simuladas, sem uma chave real.

### Clima

Tempo agora, próximos dias e maré em cidades do litoral. Não precisa de conta.

A cidade é descoberta sozinha na primeira vez, e **Trocar cidade → Descobrir minha cidade** procura de novo. A mesma cidade serve às notícias locais
da tela inicial (**Configurações do launcher → Painel do relógio → Assunto das notícias → Minha cidade**) e ao assistente, então "quais as notícias da
minha cidade?" funciona.

### 12 línguas

Em **Configurações do launcher → Idioma · Language**, uma escolha só muda a tela inicial, o clima e o assistente, que passa a ouvir e falar
nela: português, inglês, espanhol, árabe, chinês simplificado, coreano, japonês, francês, alemão, italiano, russo e turco. **O mesmo da TV**
segue a língua do aparelho. Em árabe, as telas vão da direita para a esquerda.

## Dúvidas comuns

<details><summary><b>Onde ficam as "Opções do desenvolvedor"?</b></summary>

Elas vêm escondidas. Na TV, abra **Configurações → Sistema → Sobre** (em alguns aparelhos, **Preferências do dispositivo → Sobre**), desça até
**Versão do SO do Android TV** e aperte OK **7 vezes**. Depois aperte Voltar: a opção aparece na lista. No Fire TV, aperte 7 vezes no nome do
aparelho, em **Minha Fire TV → Sobre**.

</details>

<details><summary><b>"A TV não respondeu" ou "não parece ser uma TV"</b></summary>

Confira o Wi-Fi, o endereço e se a depuração continua ligada. Se nunca responder, o aparelho pode não aceitar instalação pela rede: feche a janela,
nada foi mudado. O instalador também recusa aparelhos que dizem ter telefone, para não mexer num celular por engano. Algumas caixinhas caem nessa
regra e não podem ser usadas.

</details>

<details><summary><b>O que é o "endereço IP"?</b></summary>

É o número da sua TV dentro do seu Wi-Fi, como `192.168.1.50`. Com **Depuração por Wi-Fi**, ele aparece na própria tela da TV, com um final
depois dos dois pontos, como `192.168.1.50:37123`. Digite tudo, e use o número que está na **sua** TV.

</details>

<details><summary><b>O código não funcionou</b></summary>

O código e o final do endereço mudam toda vez que a tela é aberta. Deixe a tela aberta enquanto digita. Se fechou, abra de novo e use os
números novos. Confira também se o PC não está na rede de visitantes ou com VPN ligada.

</details>

<details><summary><b>O botão Início ainda abre a tela antiga</b></summary>

Alguns aparelhos com Google TV só aceitam a tela deles. O instalador avisa quando isso acontece. A tela nova continua na lista de apps, com o
nome **Início**, e o assistente e o clima funcionam do mesmo jeito. No Fire TV, veja [os limites](#fire-tv).

</details>

<details><summary><b>O que é a "chave"? É paga?</b></summary>

É uma senha que libera uma inteligência artificial para o assistente. A do Gemini, do Google, é grátis: não coloque cartão nem ative
faturamento. Também dá para usar [outras empresas](#outras-empresas-de-ia), algumas pagas. Não mande a chave para ninguém. Ao colar, é normal ver só `***`.

</details>

<details><summary><b>O clima mostra a cidade errada</b></summary>

A cidade é deduzida do endereço da sua internet, e alguns provedores respondem por outra. Abra o app **Clima** na TV, escolha
**Trocar cidade** e escreva a sua. As notícias e o assistente acompanham.

</details>

<details><summary><b>Quero trocar a chave ou desfazer, e a TV não conecta</b></summary>

No fim da instalação a depuração é desligada, por segurança. O `CHANGE-KEY` e o `UNDO` mostram como ligar de novo. São os passos 4 e 5
desta página.

</details>

<details><summary><b>Como eu volto ao que era antes?</b></summary>

Abra o `UNDO` no PC e siga as perguntas. Ele tira os três apps, com a chave, os bilhetes e os ajustes deles, e devolve a tela e o assistente
de antes. Seus outros apps não mudam.

</details>

## Privacidade

- **Chave da IA:** é criptografada no PC para a sua TV e fica guardada só nela. Não há chave neste repositório.
- **Tela inicial:** não tem acesso à internet. Para os timers e os botões, ela usa a Acessibilidade da TV, que mostra a ela os toques do
  controle e qual app abriu. Isso fica só na TV.
- **Perguntas:** as que precisam de IA vão para a empresa escolhida, e cada uma tem as suas regras. Na cota grátis do Gemini, o Google pode usar o conteúdo para melhorar os produtos dele, e
  pessoas podem ler. Não diga informações pessoais.
- **Pesquisas do assistente:** as palavras da busca vão para o Google Notícias e o Bing. Em perguntas com "perto de mim" ou "minha cidade", o nome
  da cidade vai junto.
- **Voz:** quem transforma a fala em texto é o serviço de voz que já vem na TV.
- **Agenda:** lida só na TV e nunca enviada à IA. Vem desligada.
- **Suas fotos:** vão do seu computador para a sua TV e para nenhum outro lugar. A TV guarda uma cópia de cada uma no tamanho da tela, sem os dados de onde
  e quando foi tirada. Os outros apps da TV não conseguem ler.
- **Bilhetes:** ficam na TV. Vão à empresa da IA se você fizer à IA uma pergunta sobre eles, ou se disser um tempo no bilhete, como "em 10 minutos",
  porque aí é a IA que liga o timer. Um "me lembra" com número, ou dito de um jeito que a TV não conhece, também vai para a IA.
- **Clima e maré:** a cidade escolhida vai para o Open-Meteo.
- **Feriados e moeda:** se você ligar essas linhas, as letras do seu país vão para o [Nager.Date](https://date.nager.at/) e as da moeda dele para o
  [AwesomeAPI](https://docs.awesomeapi.com.br/) ou o [Exchange Rate API](https://www.exchangerate-api.com). Os feriados do Brasil já estão no app.
- **Descobrir a cidade:** só quando nenhuma cidade foi escolhida ainda, ou quando você pede, a TV consulta o [GeoJS](https://www.geojs.io/), que deduz
  a cidade pelo endereço da sua internet. Sem GPS e sem o seu endereço de casa.
- **Versões novas:** uma vez por dia, a TV baixa desta página, no GitHub, um arquivo pequeno com os números das últimas versões. Nada sobre você é
  enviado. Desligue em **Configurações do agente → Avisar versão nova**.
- **A sua cidade nas notícias e no assistente:** o nome dela vai para o Google Notícias se você escolher o assunto **Minha cidade**, e para a empresa
  de IA junto com as perguntas. A segunda parte se desliga em **Configurações do agente → Usar a minha cidade**.

Achou um problema de segurança? Veja [SECURITY.md](SECURITY.md).

## Limites

- Testado em um único aparelho, com Android 11. Para Android 8 e 13, Fire OS 7 e 8, Mac e Linux, o instalador só foi ensaiado com um aparelho simulado.
- As traduções foram feitas por IA e não passaram pela revisão de quem fala cada língua. O instalador e este guia existem em inglês,
  francês, português e espanhol.
- A voz em cada língua depende das vozes que a TV tem.
- O instalador para Mac e Linux passa nos mesmos ensaios que o do Windows, mas ainda não foi usado com uma TV de verdade.
- As fotos de iPhone no formato HEIC ainda não foram testadas numa TV de verdade, e precisam do Android 9 ou mais novo. JPG e PNG servem em todas.
- As janelas para as cidades são desenhos, não fotos, e mostram a hora da sua TV, não a da cidade.
- Só aparecem os feriados do país inteiro, não os de um estado ou cidade. Alguns países, como a Índia, não estão na lista usada.
- Em outros modelos, os botões do controle podem se comportar diferente.
- As perguntas do desafio são feitas por IA e podem ter erro.
- A maré é uma estimativa. Não use para navegar.
- Se a TV for reiniciada ou ficar sem energia, o "desliga em X minutos" é descartado: o relógio pode voltar errado.
- A tela inicial passa do limite de 640 KB do projeto original.

### Fire TV

- O botão Início sempre abre a tela da Amazon. A tela nova tenta aparecer logo depois, pela Acessibilidade.
- Os relatos sobre programas parecidos são diferentes entre si. Em alguns modelos, isso pode não funcionar. Nesse caso, abra **Início** pela
  lista de apps.
- Uma atualização da Amazon pode desligar isso. Se acontecer, abra o `INSTALL` de novo.
- O microfone do controle é da Alexa, e o botão dele não pode ser trocado. No app **Agente**, escolha **Escrever** e digite.

## Para quem programa

| Pasta | O que é |
|---|---|
| [`launcher/`](launcher/) | A tela inicial, versão 4.9.0, modificada do [Clean Your TV](https://github.com/Gathin23/cleanyourtv) |
| [`assistant/`](assistant/) | O assistente, versão 4.9.0 |
| [`weather/`](weather/) | Clima e maré, versão 1.7.0, modificado do complemento Weather do Clean Your TV |
| [`apks/`](apks/) | Os três apps já compilados, que o instalador usa |
| [`tools/`](tools/) | O que os arquivos `INSTALL`, `CHANGE-KEY` e `UNDO` executam |
| [`tests/`](tests/) | Os ensaios do instalador, com uma TV de mentira. O GitHub roda a cada mudança |
| [`languages/`](languages/) | As traduções, um arquivo por língua |
| [`theme/`](theme/) | Os papéis de parede e a configuração de tela das fotos |

Os APKs da pasta `apks/` saem deste código. Para gerar os seus, com JDK 17 (`JAVA_HOME`) e Android SDK 34 (`ANDROID_HOME`):

```powershell
powershell -ExecutionPolicy Bypass -File tools\build.ps1
```

Compile os três no mesmo PC: o timer e a agenda só aceitam apps com a mesma assinatura. Pelo mesmo motivo, quem já tem os prontos precisa do
`UNDO` antes de instalar os próprios.

Quer ajudar, mesmo sem programar? Veja [CONTRIBUTING.md](CONTRIBUTING.md).

## Créditos e licença

Código sob a [licença MIT](LICENSE).

- Launcher e papéis de parede (tema `scenes`): [Clean Your TV](https://github.com/Gathin23/cleanyourtv), de Gathin e colaboradores.
- Clima: complemento Weather, de [@Sumyabazar1](https://github.com/Sumyabazar1). Dados: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).
- Fonte Outfit: SIL Open Font License 1.1 ([texto](launcher/FONT-LICENSE-OFL.txt)).
- Ícones Fluent Emoji: [licença](launcher/ICONS-LICENSE-FLUENT-EMOJI.txt).

Feito com o Claude Code. Netflix, YouTube, Gemini, NVIDIA, Fire TV e as outras marcas são dos seus donos. Este projeto não tem ligação com elas.

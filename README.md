# Uma TV mais viva

Launcher, assistente de voz e clima para Android TV, em 12 línguas, feitos e testados num
Xiaomi TV Stick 4K de 1ª geração (Android TV 11). Sem root.

**Só quer usar?** Vá direto para [Instalar](#instalar): o passo a passo tem imagens.

![Tela inicial](imagens/inicio.jpg)

## O que tem aqui

| Pasta | O que é |
|---|---|
| [`launcher/`](launcher/) | A tela inicial, modificada do [Clean Your TV](https://github.com/Gathin23/cleanyourtv). Não usa a internet. |
| [`agente/`](agente/) | Assistente de voz que usa a cota grátis do Gemini e controla a TV. |
| [`clima/`](clima/) | Clima e maré, modificado do complemento Weather do Clean Your TV. |
| [`prontos/`](prontos/) | Os três apps já compilados, que o instalador usa. |
| [`ferramentas/`](ferramentas/) | O que o `INSTALAR` e o `DESFAZER` executam. |
| [`linguas/`](linguas/) | As traduções, um arquivo por língua. |
| [`tema/`](tema/) | Os papéis de parede e a configuração de tela das fotos. |

### Tela inicial
- Painel embaixo do relógio: clima, maré, agenda, feriados, dólar, notícias e bilhetes.
- Função de cada botão do controle à sua escolha. Desligar, volume, setas e OK não mudam.
- Proteção de tela com 11 cenas, entre elas a **Janela do Recife**, que segue a hora, a lua e a chuva de verdade.
- Fogos de artifício pelas setas do controle e contagem regressiva para o Ano-Novo.

| | |
|---|---|
| ![Janela do Recife](imagens/janela-do-recife.jpg) | ![Virada](imagens/virada.jpg) |
| ![Painel do relógio](imagens/painel.jpg) | ![Proteção de tela](imagens/protecao-de-tela.jpg) |

### Assistente
| Diga | Acontece |
|---|---|
| "aumenta o volume", "abre o YouTube" | Faz na hora, sem usar IA |
| "me avisa em 12 minutos", "desliga a TV em meia hora" | Timer por cima de qualquer app |
| "anota comprar café" | Bilhete na tela inicial |
| "desafio sobre futebol" | Jogo de perguntas para dois times |
| "conta uma história sobre uma jangada" | História narrada no escuro |
| "canal da sorte" | Uma busca surpresa no YouTube |
| qualquer outra pergunta | Resposta do Gemini, com pesquisa de notícias se precisar |

| | |
|---|---|
| ![Desafio](imagens/desafio.jpg) | ![História](imagens/historia.jpg) |

### Línguas
Em **Configurações do launcher → Idioma · Language**, uma escolha só muda a tela inicial, o clima e o assistente, que passa a
ouvir e falar nela: português, inglês, espanhol, árabe, chinês simplificado, coreano, japonês, francês, alemão, italiano, russo e
turco. **O mesmo da TV** segue a língua do aparelho.

## Instalar

Leva uns 15 minutos e não precisa saber programar. Você vai usar um **PC com Windows** e o **controle da TV**, com o PC e a TV no
mesmo Wi-Fi. As imagens são ilustrações: na sua TV, os nomes podem mudar um pouco.

### Funciona no meu stick?

| Aparelho | Funciona? |
|---|---|
| Xiaomi TV Stick 4K (1ª geração, Android 11) | ✅ Testado |
| Outros sticks, caixinhas e TVs com **Android TV ou Google TV, Android 11 ou mais novo** | 🟡 Deve funcionar, mas ainda não foi testado |
| Aparelhos com Android 10 ou mais antigo | ❌ Não. O instalador avisa e não muda nada |
| Fire TV Stick (Amazon) | ❌ Não é compatível com este instalador |
| Roku, Apple TV, TVs Samsung (Tizen) e LG (webOS) | ❌ Não usam Android TV |

Para ver a versão, abra na TV **Configurações → Sistema → Sobre**. Em alguns aparelhos, é **Preferências do dispositivo → Sobre**.

### 1. Baixe no PC
No alto desta página, clique no botão verde **Code** e depois em **Download ZIP**.

![Botão Code e opção Download ZIP](imagens/instalar/1-baixar.jpg)

### 2. Extraia e abra o INSTALAR
Clique com o botão direito no arquivo baixado e escolha **Extrair tudo**. Na pasta que aparecer, dê dois cliques em **INSTALAR**.

![Extrair o ZIP e abrir o INSTALAR](imagens/instalar/2-extrair.jpg)

O Windows pode mostrar um aviso, porque o arquivo veio da internet. Se você confia em quem mandou, clique em **Mais informações** e em
**Executar assim mesmo**.

![Aviso do Windows](imagens/instalar/3-aviso-do-windows.jpg)

O instalador pergunta se pode baixar um programa gratuito do Google, que faz o PC conversar com a TV. Digite **S** e aperte Enter.

### 3. Na TV, libere as opções do desenvolvedor
Abra **Configurações → Sistema → Sobre**, desça até **Versão do SO do Android TV** (ou **Build**) e aperte OK **7 vezes seguidas**.

![Apertar OK sete vezes na versão do sistema](imagens/instalar/4-modo-desenvolvedor.jpg)

### 4. Veja qual opção a sua TV tem
Aperte Voltar uma vez, entre em **Opções do desenvolvedor** e procure as opções da imagem. No PC, digite **1** ou **2**. Se aparecerem
as duas, escolha **1**.

![Depuração por Wi-Fi ou Depuração USB](imagens/instalar/5-qual-opcao.jpg)

### 5. Conecte o PC à TV

**A. Se você digitou 1:** na TV, entre em **Depuração por Wi-Fi**, ligue a chavinha e escolha **Parear o dispositivo com um código de
pareamento**. Deixe essa tela aberta e digite no PC os números que ela mostra.

![Digitar no PC o endereço e o código da TV](imagens/instalar/6-codigo.jpg)

Se o PC pedir **outro endereço**, aperte Voltar uma vez na TV e digite o que aparece na tela **Depuração por Wi-Fi**.

**B. Se você digitou 2:** ligue **Depuração USB** e digite no PC o endereço IP da TV, que fica em **Configurações → Rede e Internet → (o seu
Wi-Fi)**. Não precisa de cabo. Quando a pergunta aparecer na TV, marque **Sempre permitir** e escolha **Permitir**.

![Permitir a depuração na TV](imagens/instalar/7-permissao.jpg)

### 6. Responda às perguntas
Confira se o nome é o da sua TV. Depois, o instalador coloca os apps e pergunta antes de ligar cada coisa: **S** é sim, **N** é não.

![Perguntas do instalador](imagens/instalar/8-perguntas.jpg)

### 7. Coloque a chave do assistente (opcional)
O instalador abre o site do Google. Entre com a sua conta, crie a chave gratuita, copie e cole na janela do instalador com o botão direito do
mouse. Sem a chave, volume, abrir apps, timers e bilhetes funcionam do mesmo jeito.

![Criar e colar a chave](imagens/instalar/9-chave.jpg)

No fim, o instalador oferece desligar a depuração. Responda **S**: ela só serve para instalar.

### 8. Pronto!
Aperte o botão **Início** do controle. A sua TV deve ficar assim:

![Tela inicial pronta](imagens/inicio.jpg)

- Abra o app **Clima** e escolha a sua cidade.
- Aperte o botão do microfone, permita o uso e diga "aumenta o volume".
- Para mudar a língua ou a aparência, abra **Configurações do launcher**, no alto da tela.

Se algo falhar no meio, abra o `INSTALAR` de novo: repetir não estraga nada.

| Arquivo | Para que serve |
|---|---|
| `INSTALAR` | Coloca tudo na TV |
| `TROCAR-CHAVE` | Coloca ou troca a chave gratuita do assistente de voz |
| `DESFAZER` | Tira tudo e devolve a tela e o assistente de antes |

### O que ele faz na TV
- Instala três apps: tela inicial, clima e assistente. **Não apaga nem desativa nada** que já existe.
- Pergunta antes de ligar os botões do controle, trocar o assistente e desligar a depuração.
- Baixa no PC um programa do Google (`platform-tools`), se você autorizar. Ele fica só nesta pasta.

### Dúvidas comuns
<details><summary><b>Onde ficam as "Opções do desenvolvedor"?</b></summary>

Elas vêm escondidas. Na TV, abra **Configurações → Sistema → Sobre** (em alguns aparelhos, **Preferências do dispositivo →
Sobre**), desça até **Versão do SO do Android TV** e aperte OK **7 vezes**. Depois aperte Voltar: a opção aparece na lista.
</details>
<details><summary><b>O que é o "endereço IP"?</b></summary>

É o número da sua TV dentro do seu Wi-Fi, como `192.168.1.50`. Com **Depuração por Wi-Fi**, ele aparece na própria tela da TV,
com um final depois dos dois pontos, como `192.168.1.50:37123`. Digite tudo, e use o número que está na **sua** TV.
</details>
<details><summary><b>O código não funcionou</b></summary>

O código e o final do endereço mudam toda vez que a tela é aberta. Deixe a tela aberta enquanto digita. Se fechou, abra de novo e use
os números novos. Confira também se o PC não está na rede de visitantes ou com VPN ligada.
</details>
<details><summary><b>O botão Início ainda abre a tela antiga</b></summary>

Alguns aparelhos com Google TV só aceitam a tela deles. O instalador avisa quando isso acontece. A tela nova continua na lista de apps, e o
assistente e o clima funcionam do mesmo jeito.
</details>
<details><summary><b>O que é a "chave"? É paga?</b></summary>

É uma senha que libera o Gemini, a inteligência artificial do Google, para o assistente. Você cria a sua de graça, com a sua conta
Google. Não coloque cartão nem ative faturamento. Não mande a chave para ninguém. Ao colar, é normal ver só `***`.
</details>
<details><summary><b>O clima mostra Recife</b></summary>

É a cidade que vem de fábrica. Abra o app **Clima** na TV e escolha a sua.
</details>
<details><summary><b>Quero trocar a chave ou desfazer, e a TV não conecta</b></summary>

No fim da instalação a depuração é desligada, por segurança. O `TROCAR-CHAVE` e o `DESFAZER` mostram como ligar de novo.
</details>

<details><summary><b>Para quem programa: compilar em vez de usar os apps prontos</b></summary>

Os APKs da pasta [`prontos/`](prontos/) saem deste código. Para gerar os seus, com JDK 17 (`JAVA_HOME`) e Android SDK 34
(`ANDROID_HOME`):

```powershell
powershell -ExecutionPolicy Bypass -File ferramentas\compilar.ps1
```

Para corrigir uma tradução, mude o arquivo em [`linguas/`](linguas/) e rode `python linguas/importar.py`, que confere tudo e
atualiza os três apps.

Compile os três no mesmo PC: o timer e a agenda só aceitam apps com a mesma assinatura. Pelo mesmo motivo, quem já tem os
prontos precisa do `DESFAZER` antes de instalar os próprios.
</details>

## Privacidade

- **Chave do Gemini:** é criptografada no PC para a sua TV e fica guardada só nela. Não há chave neste repositório.
- **Perguntas:** as que precisam de IA vão para o Gemini. Na cota grátis, o Google pode usar o conteúdo para
  melhorar os produtos dele.
- **Agenda:** lida só na TV e nunca enviada ao Gemini. Vem desligada.
- **Bilhetes:** ficam na TV e só vão ao Gemini se você fizer à IA uma pergunta sobre eles.
- **Clima e maré:** a cidade escolhida vai para o Open-Meteo.

## Limites

- Testado em um único aparelho, com Android 11. O instalador já trata o Android 13, mas isso ainda não foi testado em um aparelho de verdade.
- As traduções foram feitas por IA e não passaram pela revisão de quem fala cada língua. O instalador é só em português.
- A voz em cada língua depende das vozes que a TV tem. Em árabe, os textos mudam, mas as telas continuam da esquerda para a direita.
- Feriados e a linha do dólar continuam sendo os do Brasil em qualquer língua.
- Em outros modelos, os botões do controle podem se comportar diferente.
- As perguntas do desafio são feitas por IA e podem ter erro.
- A maré é uma estimativa. Não use para navegar.
- Se a TV for reiniciada ou ficar sem energia, o "desliga em X minutos" é descartado: o relógio pode voltar errado.
- O launcher passa do limite de 640 KB do projeto original.

## Créditos e licença

Código sob a [licença MIT](LICENSE).

- Launcher e papéis de parede (tema `scenes`): [Clean Your TV](https://github.com/Gathin23/cleanyourtv), de Gathin e colaboradores.
- Clima: complemento Weather, de [@Sumyabazar1](https://github.com/Sumyabazar1). Dados: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).
- Fonte Outfit: SIL Open Font License 1.1 ([texto](launcher/FONT-LICENSE-OFL.txt)).
- Ícones Fluent Emoji: [licença](launcher/ICONS-LICENSE-FLUENT-EMOJI.txt).

Modificações feitas com a ajuda do Claude Code. Netflix, YouTube, Gemini e as outras marcas são dos seus donos; este projeto
não tem ligação com elas.

# Como ajudar · How to help

[Português](#português) · [English](#english)

## Português

Não precisa saber programar para ajudar.

### Conte se funcionou no seu aparelho

É a ajuda mais útil: o projeto só foi testado em um aparelho.

1. Abra [uma issue](https://github.com/Arthur-dev123/better-tv/issues/new/choose) e escolha **Funcionou / não funcionou no meu aparelho**.
2. Diga o modelo, a versão do sistema e o que funcionou.
3. Se deu erro, copie a frase que o instalador mostrou.

**Antes de enviar, confira** se o texto e as fotos não mostram a chave do Gemini, o endereço IP, o código de pareamento, o nome do Wi-Fi ou a
sua conta.

### Corrija uma tradução

As traduções foram feitas por IA. Se você fala uma das línguas, a sua correção vale muito.

- **Sem programar:** abra uma issue com a frase errada, a frase certa e a língua.
- **Programando:** mude a linha no arquivo da pasta [`linguas/`](linguas/), sem trocar a ordem das linhas nem marcas como `%1$s`. Depois rode
  `python linguas/importar.py`, que confere tudo e atualiza os três apps.
- **Instalador em inglês:** fica em [`ferramentas/textos-ingles.txt`](ferramentas/textos-ingles.txt). A primeira linha é a frase em português, e a
  de baixo é a tradução. Não mude a linha em português.

### Compile

Com JDK 17 (`JAVA_HOME`) e Android SDK 34 (`ANDROID_HOME`), no Windows:

```powershell
powershell -ExecutionPolicy Bypass -File ferramentas\compilar.ps1
```

O script roda os testes, compila os três apps e atualiza a pasta `prontos/`. Compile os três no mesmo PC, porque eles precisam da mesma
assinatura. Se a TV já tem os apps prontos, rode o `DESFAZER` antes de instalar os seus.

### Mande uma mudança

- Uma mudança por pull request, com uma frase dizendo o que ela resolve.
- Diga em qual aparelho você testou. Se não testou, diga também.
- Usou IA? Tudo bem, este projeto também usa. Só conte.
- Se um texto do instalador ou um passo mudar, atualize `README.md` e `README.en.md` juntos.

## English

You do not need to know how to program to help.

### Tell us if it worked on your device

This is the most useful help: the project was tested on only one device.

1. Open [an issue](https://github.com/Arthur-dev123/better-tv/issues/new/choose) and choose **It worked / did not work on my device**.
2. Say the model, the system version and what worked.
3. If there was an error, copy the sentence the installer showed.

**Before sending, check** that the text and photos do not show the Gemini key, the IP address, the pairing code, the Wi-Fi name or your account.

### Fix a translation

The translations were made by AI. If you speak one of the languages, your correction is worth a lot.

- **Without programming:** open an issue with the wrong sentence, the right one and the language.
- **Programming:** change the line in the file in [`linguas/`](linguas/), keeping the order of the lines and marks such as `%1$s`. Then run
  `python linguas/importar.py`, which checks everything and updates the three apps.
- **English installer:** it is in [`ferramentas/textos-ingles.txt`](ferramentas/textos-ingles.txt). The first line is the Portuguese sentence, and
  the one below is the translation. Do not change the Portuguese line.

### Build

With JDK 17 (`JAVA_HOME`) and Android SDK 34 (`ANDROID_HOME`), on Windows:

```powershell
powershell -ExecutionPolicy Bypass -File ferramentas\compilar.ps1
```

The script runs the tests, builds the three apps and updates the `prontos/` folder. Build all three on the same PC, because they need the same
signature. If the TV already has the ready-made apps, run `UNDO` before installing yours.

### Send a change

- One change per pull request, with a sentence saying what it solves.
- Say which device you tested on. If you did not test, say that too.
- Used AI? That is fine, this project does too. Just say so.
- If an installer text or a step changes, update `README.md` and `README.en.md` together.

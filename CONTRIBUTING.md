# How to help

You do not need to know how to program to help.

## Tell us if it worked on your device

This is the most useful help: the project was tested on only one device.

1. Open [an issue](https://github.com/Arthur-dev123/better-tv/issues/new/choose) and choose **It worked / did not work on my device**.
2. Say the model, the system version and what worked.
3. If there was an error, copy the sentence the installer showed.

**Before sending, check** that the text and photos do not show the AI key, the IP address, the pairing code, the Wi-Fi name or your account.

## Fix a translation

The translations were made by AI. If you speak one of the languages, your correction is worth a lot.

- **Without programming:** open an issue with the wrong sentence, the right one and the language.
- **Programming:** change the line in the file in [`languages/`](languages/), keeping the order of the lines and marks such as `%1$s`. Then run
  `python languages/apply.py`, which checks everything and updates the three apps.
- **Portuguese installer:** it is in [`tools/portuguese.txt`](tools/portuguese.txt). The first line is the English sentence, as it is in the
  scripts, and the one below is the translation. Do not change the English line.

## Build

With JDK 17 (`JAVA_HOME`) and Android SDK 34 (`ANDROID_HOME`), on Windows:

```powershell
powershell -ExecutionPolicy Bypass -File tools\build.ps1
```

The script runs the tests, builds the three apps and updates the `apks/` folder. Build all three on the same PC, because they need the same
signature. If the TV already has the ready-made apps, run `UNDO` before installing yours.

## Send a change

- One change per pull request, with a sentence saying what it solves.
- Say which device you tested on. If you did not test, say that too.
- Used AI? That is fine, this project does too. Just say so.
- If an installer text or a step changes, update `README.md`, `README.fr.md`, `README.pt.md` and `README.es.md` together.

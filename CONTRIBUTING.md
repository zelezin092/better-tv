# How to help

You do not need to know how to program to help.

## Tell us if it worked on your device

This is the most useful help: the project was tested on only one device.

1. Open [an issue](https://github.com/zelezin092/better-tv/issues/new/choose) and choose **It worked / did not work on my device**.
2. Say the model, the system version and what worked.
3. If there was an error, copy the sentence the installer showed.

**Before sending, check** that the text and photos do not show the AI key, the IP address, the pairing code, the Wi-Fi name or your account.

## Fix a translation

The translations were made by AI. If you speak one of the languages, your correction is worth a lot.

- **Without programming:** open an issue with the wrong sentence, the right one and the language.
- **Programming:** change the line in the file in [`languages/`](languages/), keeping the order of the lines and marks such as `%1$s`. Then run
  `python languages/apply.py`, which checks everything and updates the three apps.
- **Installer:** its texts are in [`french.txt`](tools/french.txt), [`portuguese.txt`](tools/portuguese.txt) and [`spanish.txt`](tools/spanish.txt).
  The first line is the English sentence, as it is in the scripts, and the one below is the translation. Do not change the English line.

## Build

With JDK 17 (`JAVA_HOME`) and Android SDK 34 (`ANDROID_HOME`), on Windows:

```powershell
powershell -ExecutionPolicy Bypass -File tools\build.ps1
```

The script runs the tests, builds the three apps and updates the `apks/` folder. Build all three on the same PC, because they need the same
signature. If the TV already has the ready-made apps, run `UNDO` before installing yours.

## Test the installer

With Python 3.9 or newer. It uses a pretend TV: nothing is downloaded and no device is touched.

```sh
python tests/run.py
```

The Windows installer is `tools/*.ps1` and the Mac and Linux one is `tools/*.sh`. They ask the same questions: change both together. GitHub runs these
tests, and the apps' own, at every change.

## Publish a version

For the project's owner: put the new `versionCode` in the apps, run `tools\build.ps1`, write a `## 1.0.1 (...)` section in `CHANGELOG.md`, and push a tag
with the same number, such as `v1.0.1`. GitHub checks the apps and creates the page in Releases, and the TVs tell their owners.

## Send a change

- One change per pull request, with a sentence saying what it solves.
- Say which device you tested on. If you did not test, say that too.
- Used AI? That is fine, this project does too. Just say so.
- If an installer text or a step changes, update `README.md`, `README.fr.md`, `README.pt.md` and `README.es.md` together.

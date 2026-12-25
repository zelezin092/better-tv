<h1 align="center">better-tv</h1>

<p align="center"><b>A beautiful home screen, weather and a voice assistant for your Android TV stick.</b><br>
No root, and an installer that asks simple questions.</p>

<p align="center"><b>English</b> · <a href="README.fr.md">Français</a> · <a href="README.pt.md">Português</a> · <a href="README.es.md">Español</a></p>

<p align="center">
<a href="#does-it-work-on-my-device">Does it work on mine?</a> ·
<a href="#install">Install</a> ·
<a href="#what-it-does">What it does</a> ·
<a href="#common-questions">Questions</a> ·
<a href="#privacy">Privacy</a> ·
<a href="#limits">Limits</a> ·
<a href="CHANGELOG.md">Changes</a> ·
<a href="https://github.com/zelezin092/better-tv/releases">Downloads</a>
</p>

![better-tv on the TV: the home screen, a question to the assistant and the windows on Paris, New York and Tokyo](images/demo.webp)

> [!IMPORTANT]
> **This project is vibecoded.** The assistant, the installer, this page and the changes to the other two apps were written by
> artificial intelligence, Claude Code.
>
> - It was tested on **one single device**: a Xiaomi TV Stick 4K, 1st generation, with Android 11.
> - The three apps were opened and checked on that TV. The **installer** for Windows also ran on it, but only over apps that were
>   already there. A first installation on a clean TV, Mac, Linux and Fire TV were only tested with simulated devices.
> - It may have bugs. **Use it at your own risk.**
> - Don't like it? The **`UNDO`** file removes the apps and brings back the previous screen and assistant.

## Does it work on my device?

| Device | Does it work? | What to expect |
|---|---|---|
| **Xiaomi TV Stick 4K, 1st generation** (Android 11) | ✅ Tested | Everything |
| Others with **Android TV or Google TV, Android 9 or newer**. Examples: Mi TV Stick, Chromecast with Google TV, onn, Realme, TCL | 🟡 Should work, not tested | Everything, but some with Google TV do not let the home screen be changed. On Android 9 the assistant opens from the list of apps, not from the microphone button |
| Android TV with **Android 8** | 🟡 Should partly work, not tested | Home screen and weather only, no assistant |
| **Fire TV with Fire OS 7 or 8** | 🟡 Should partly work, not tested | Home screen, weather and assistant with **typed** questions. See [the Fire TV limits](#fire-tv) |
| Boxes with plain Android, without Android TV | 🟡 Maybe, in part | The installer asks before going on |
| Fire TV with **Fire OS 6 or older** | ❌ No | Its Android is too old |
| Fire TV with **Vega OS**: Fire TV Stick 4K Select (2025) and Fire TV Stick HD (2026) | ❌ No | It does not run Android apps. Its software version starts with 1 |
| Roku, Apple TV, Samsung (Tizen) and LG (webOS) TVs | ❌ No | They do not use Android |

**How to see the version:** on the TV, open **Settings → System → About**. On some devices it is **Settings → Device Preferences → About**. On a
Fire TV it is **Settings → My Fire TV → About**.

Used it on another device? [Tell us if it worked](https://github.com/zelezin092/better-tv/issues/new/choose). It helps a lot.

## Install

It takes about 15 minutes. You do not need to know how to program or use a cable. You will need:

- a **PC**. The steps show Windows; on Mac and Linux only [the way to open it](#mac-and-linux) changes;
- the **TV remote**;
- the PC and the TV **on the same Wi-Fi**.

The pictures are drawings with example numbers. On your TV, names may differ a little.

### 1. Download it on the PC

At the top of [the project page](https://github.com/zelezin092/better-tv), click the green **Code** button and then **Download ZIP**. Older versions are on [the downloads page](https://github.com/zelezin092/better-tv/releases).

![Project page: first click on Code, second click on Download ZIP](images/install/1-download.jpg)

### 2. Extract it and open INSTALL

1. Right-click the downloaded file and choose **Extract All**.
2. Open the folder that appears. If there is another folder with the same name inside it, open that one too.
3. Double-click **INSTALL**.

![Right-click the ZIP to extract it and double-click INSTALL](images/install/2-extract.jpg)

Windows may show a blue warning, because the file came from the internet. If you trust the project, click **More info** and then **Run
anyway**.

![Windows warning: click More info and then Run anyway](images/install/2-windows-warning.jpg)

### 3. Answer the first two questions

A black window with text opens. That is normal. To answer, type **Y** (yes) or **N** (no) and press **Enter**.

1. **Download it now?** This is a free program from Google, about 8 MB, that lets the PC talk to the TV. Type **Y**. It only appears the first time.
2. **Is the device an Amazon Fire TV?** Type **Y** if it is. For anything else, type **N**.

![Installer window asking whether the device is a Fire TV](images/install/3-is-it-fire-tv.jpg)

From here on, follow only the path for your device:

| Path | Who it is for |
|---|---|
| **A** | Android TV or Google TV that has the **Wireless debugging** option |
| **B** | Android TV or Google TV that only has **USB debugging** |
| **C** | Fire TV |

Not sure if it is A or B? You find out in the next step.

### 4. On the TV, turn on debugging

"Debugging" is the permission that lets the PC install apps on the TV. It comes hidden. At the end, the installer offers to turn it off.

#### Paths A and B: Android TV and Google TV

1. Open **Settings → System → About**.
2. Go down to **Android TV OS build** (or **Build**, or **Build number**) and press OK **7 times in a row**.

![About screen on the TV: press OK seven times on the system build](images/install/4-developer-mode.jpg)

3. Press **Back** once and open **Developer options**.
4. Go down the list and see which option your TV has. On the PC, type **1** or **2**. If both are there, choose **1**.

![Developer options: with Wireless debugging type 1, with only USB debugging type 2](images/install/4-which-option.jpg)

#### Path C: Fire TV

1. Open **Settings → My Fire TV → About**.
2. Look at **Software Version**. If it says **Vega OS** or starts with **1**, stop here: that model does not run Android apps.
3. On the first item in the list, the device's name, press the centre button **7 times**.
4. Press **Back**, open **Developer options** and turn on **ADB debugging**.

![Fire TV: press seven times on the device's name and turn on ADB debugging](images/install/4-fire-tv.jpg)

### 5. Connect the PC to the TV

#### Path A: you typed 1

1. On the TV, open **Wireless debugging** and turn the switch on.
2. Choose **Pair device with pairing code** and leave that screen open.

![Wireless debugging screen: turn the switch on and open the pairing code](images/install/5-wireless-debugging.jpg)

3. On the PC, type the **IP address & Port**, colon included. Then type the **6-digit code**.

![Type on the PC the address and the code shown on the TV](images/install/5-code.jpg)

If the PC asks for **another address**, press Back once on the TV and type the one shown on the **Wireless debugging** screen. Its end is
different from the first one.

#### Path B: you typed 2

1. On the TV, turn on **USB debugging**. No cable is needed.
2. Find the TV's IP address in **Settings → Network & Internet → (your Wi-Fi)** and type it on the PC.
3. Look at the TV: tick **Always allow** and choose **Allow**.

![Type the IP address on the PC and choose Allow on the TV](images/install/5-permission.jpg)

#### Path C: Fire TV

1. Find the IP address in **Settings → My Fire TV → About → Network** and type it on the PC.
2. Look at the TV: tick **Always allow** and choose **OK**.

![Fire TV: IP address on the Network screen, typed on the PC, and the permission on the TV](images/install/5-fire-tv.jpg)

### 6. Answer the questions

Check that the name shown is your device's. The installer puts the apps in and asks before turning each thing on.

#### Paths A and B: Android TV and Google TV

![Installer questions: confirm the TV, turn on the buttons and change the assistant](images/install/6-questions.jpg)

If the TV asks which home screen to use, choose **Home** and then **Always**.

Some questions depend on the Android version: the one about changing the assistant only appears from Android 10 on.

#### Path C: Fire TV

The installer asks for a test: open any app on the TV and press the **Home** button (the little house). Amazon's screen comes up first, and the
new one tries to open right after it. On the PC, answer whether it came up.

![Fire TV: press the Home button and answer whether the new screen came up](images/install/6-fire-tv.jpg)

It did not come up? Type **N**. Open the new screen from the list of apps, where it is called **Home**. The rest works.

### 7. Add the assistant's key (optional)

**Android 8?** This step does not appear, because the assistant does not work on it. Go to step 8.

The key is a password that lets the assistant use one company's artificial intelligence. **If in doubt, choose 1, Gemini, by Google: it is free.**
See [the other companies](#other-ai-companies).

1. Type the number of the company. The installer opens its site. For Gemini it is <https://aistudio.google.com/apikey>. Sign in with your account.
2. Click **Create API key** and copy the key. **Do not add a card or turn billing on.**
3. Go back to the installer window, right-click in it to paste (on Mac and Linux, paste as usual), and press **Enter**.

![Create the key on Google's site and paste it into the installer window](images/install/7-key.jpg)

Not now? Type **N**. Volume, opening apps, timers and notes work without the key. To add it later, open `CHANGE-KEY`.

### 8. Close the door and enjoy

The installer offers to turn debugging off. Answer **Y**: it was only needed to install.

![The installer turns debugging off and shows Done](images/install/8-close.jpg)

Press the **Home** button on the remote. Your TV should look a bit like this, in your TV's language:

![Finished home screen, with clock, weather and apps](images/home.jpg)

Now:

- Open the **Weather** app and check the city. It is found from your internet address and can be a neighbouring one: **Change city** fixes it.
- **Changed the assistant?** Press the microphone button, allow it, and say "volume up".
- **Android 9, or did not change it?** Open the **Agente** app from the list of apps and ask the same.
- **Fire TV?** Open the **Agente** app, choose **Type** and ask "open YouTube".
- Is an app missing from the new screen? Press the button with little squares, at the top, and add it. This is common on Fire TV and on boxes.
- To change the language or the look, open **Launcher settings**, at the top of the screen. "Launcher" is the technical name for the home
  screen.

If something fails halfway, open `INSTALL` again. Repeating it does no harm.

### The four files

| File | What it is for |
|---|---|
| `INSTALL` | Puts everything on the TV |
| `CHANGE-KEY` | Adds or changes the assistant's key, or changes company |
| `PHOTOS` | Sends your own pictures to the TV, for the wallpaper and the screensaver, or takes them off it |
| `UNDO` | Removes everything and brings back the previous screen and assistant |

The installer speaks English, French, Portuguese or Spanish, following the language of the computer. On Mac and Linux, the files end in `.sh`.

**New version?** Download the project again, copy the `data` subfolder from the old folder into the new one, and open `INSTALL`. The settings, the
notes and the key stay on the TV. The home screen tells you when there is a new version.

Keep the project folder on the PC. The `data` subfolder, created by the installer, remembers how your TV was before. Do not send that
subfolder to anyone.

### What the installer does on the TV

- Installs the apps: home screen, weather and assistant. It **does not delete or disable anything** that is already there.
- Sets the **Home** button to open the new home screen, if the TV allows it. On a Fire TV, it asks first.
- Asks before turning on the remote buttons, changing the assistant and turning debugging off.
- Downloads a Google program (`platform-tools`) to the PC, if you allow it. It stays in the project folder only.

### Mac and Linux

The questions and the steps on the TV are the same. Only the way to open the files changes:

1. Download the ZIP and extract it.
2. Open the **Terminal**, type `cd ` with a space at the end, drag the project folder into the window and press **Enter**.
3. Type this and press **Enter**:

```sh
bash INSTALL.sh
```

To send photos, use `bash PHOTOS.sh`; to change the key, `bash CHANGE-KEY.sh`; to undo, `bash UNDO.sh`. If you already have Google's `adb`, it is used. If not, the installer offers to
download it. On a Linux computer with an ARM processor, install your system's `adb` package first.

## What it does

### Home screen

- Panel under the clock: weather, tide, calendar, holidays, exchange rates, news and notes. The news can be about **your city**, and the holidays and money are your country's.
- You choose what each button on the remote does. Power, volume, arrows and OK do not change.
- Screensaver with 18 scenes. Seven are windows on a city: **Recife, São Paulo, New York, Toronto, Paris, London and Tokyo**. They follow the time on
  your TV, the moon and the rain outside. The clock has four faces: Classic, Stacked, Analogue and Flip.
- Fireworks from the remote's arrows and a countdown to New Year.
- An aquarium whose fish come when OK drops food, and a game of snake for the arrows.
- Your own pictures as the wallpaper and in the screensaver. Open `PHOTOS` on the computer; then choose **My photos** in **Launcher settings → Wallpaper**.
  There is room for 200.

![Windows on Paris, New York and Tokyo](images/city-windows.jpg)

| | |
|---|---|
| ![Window on Recife screensaver, by day](images/window-on-recife.jpg) | ![Fireworks with the words Happy 2027](images/new-year.jpg) |
| ![Settings of the line under the clock](images/clock-panel.jpg) | ![Screensaver settings](images/screensaver.jpg) |

### Assistant

On the TV, the app is called **Agente**, in every language. Speak with the microphone button. On a Fire TV, and on devices where the microphone cannot be
used, the **Talk** button becomes **Type** and you write.

| Ask | What happens | Needs the key? |
|---|---|---|
| "volume up", "open YouTube" | Done at once, without AI | No |
| "remind me in 12 minutes", "turn off the TV in 30 minutes" | A timer on top of any app | No |
| "what time is it", "what's the weather", "what is 12 times 8" | Answered at once, without AI. The weather comes from the Weather app | No |
| "write down buy coffee" | A note on the home screen | No |
| "Tokyo screensaver", "next wallpaper", "feed the fish" | The look of the TV changes at once, without AI | No |
| "lucky channel" | A surprise search on YouTube | No |
| "quiz about football" | A question game for two teams | Yes |
| "tell me a story about a sailboat" | A story told in the dark | Yes |
| any other question | An answer from the chosen AI, with a news search if needed | Yes |

| | |
|---|---|
| ![Question game for two teams](images/quiz.jpg) | ![List of AI companies in the assistant's settings](images/ai-company.jpg) |

### Other AI companies

The assistant is ready for Gemini and accepts keys from other companies. Open `CHANGE-KEY`, choose the company and paste its key. The keys are
kept side by side: to switch between them, open the **Agente** app and use **Settings → AI company**.

| Company | Cost | Where to create the key |
|---|---|---|
| **Gemini, by Google** (recommended) | Free, with limits | <https://aistudio.google.com/apikey> |
| NVIDIA | Free, with limits | <https://build.nvidia.com/settings/api-keys> |
| Groq | Free, with limits | <https://console.groq.com/keys> |
| OpenRouter | Only the free models appear on the TV | <https://openrouter.ai/settings/keys> |
| Cerebras | Paid; gives some credit to start | <https://cloud.cerebras.ai> |
| Mistral | Paid | <https://console.mistral.ai/api-keys> |
| OpenAI | Paid | <https://platform.openai.com/api-keys> |
| DeepSeek | Paid | <https://platform.deepseek.com/api_keys> |
| xAI | Paid | <https://console.x.ai> |

Checked in December 2026; prices and limits change, so see each site. **Only Gemini was really used.** The others passed tests with simulated
answers, without a real key.

### Weather

The weather now, the next days, and the tide in coastal cities. No account needed.

The city is found by itself the first time, and **Change city → Find my city** looks for it again. The same city serves the local news on the home
screen (**Launcher settings → Line under the clock → News topic → My city**) and the assistant, so "what is the news in my city?" works.

### 12 languages

In **Launcher settings → Language**, a single choice changes the home screen, the weather and the assistant, which then listens and speaks in it:
Portuguese, English, Spanish, Arabic, Simplified Chinese, Korean, Japanese, French, German, Italian, Russian and Turkish. **Same as the TV**
follows the device's language. In Arabic, the screens run from right to left.

## Common questions

<details><summary><b>Where are the "Developer options"?</b></summary>

They come hidden. On the TV, open **Settings → System → About** (on some devices, **Device Preferences → About**), go down to **Android TV OS
build** and press OK **7 times**. Then press Back: the option appears in the list. On a Fire TV, press 7 times on the device's name, in **My Fire
TV → About**.

</details>

<details><summary><b>"The TV did not answer" or "does not look like a TV"</b></summary>

Check the Wi-Fi, the address, and that debugging is still on. If it never answers, the device may not accept installation over the network: close the
window, nothing was changed. The installer also refuses devices that say they have a telephone, so that it never touches a phone by mistake. Some boxes
fall under that rule and cannot be used.

</details>

<details><summary><b>What is the "IP address"?</b></summary>

It is your TV's number inside your Wi-Fi, like `192.168.1.50`. With **Wireless debugging**, it is shown on the TV screen itself, with an ending
after a colon, like `192.168.1.50:37123`. Type all of it, and use the number on **your** TV.

</details>

<details><summary><b>The code did not work</b></summary>

The code and the end of the address change every time the screen is opened. Leave the screen open while you type. If you closed it, open it again
and use the new numbers. Also check that the PC is not on the guest network or using a VPN.

</details>

<details><summary><b>The Home button still opens the old screen</b></summary>

Some devices with Google TV only accept their own screen. The installer tells you when that happens. The new screen stays in the list of apps,
where it is called **Home**, and the assistant and the weather work just the same. For Fire TV, see [the limits](#fire-tv).

</details>

<details><summary><b>What is the "key"? Does it cost money?</b></summary>

It is a password that opens an artificial intelligence to the assistant. The one for Gemini, by Google, is free: do not add a card or turn
billing on. [Other companies](#other-ai-companies) work too, some of them paid. Do not send the key to anyone. When you paste it, seeing only `***` is normal.

</details>

<details><summary><b>The weather shows the wrong city</b></summary>

The city is guessed from your internet address, and some providers answer from another one. Open the **Weather** app on the TV, choose
**Change city** and type yours. The news and the assistant follow it.

</details>

<details><summary><b>I want to change the key or undo, and the TV does not connect</b></summary>

At the end of the installation debugging is turned off, for safety. `CHANGE-KEY` and `UNDO` show how to turn it on again. It is steps 4 and 5 of
this page.

</details>

<details><summary><b>How do I go back to how it was?</b></summary>

Open `UNDO` on the PC and follow the questions. It removes the three apps, with their key, notes and settings, and brings back the previous screen
and assistant. Your other apps do not change.

</details>

## Privacy

- **AI key:** it is encrypted on the PC for your TV and kept only there. There is no key in this repository.
- **Home screen:** it has no internet access. For the timers and the buttons it uses the TV's Accessibility, which shows it the remote's key
  presses and which app opened. This stays on the TV.
- **Questions:** the ones that need AI go to the chosen company, and each has its own rules. On Gemini's free quota, Google may use the content to improve its products, and people may read
  it. Do not say personal information.
- **The assistant's searches:** the search words go to Google News and Bing. In questions with "near me" or "my city", the city's name goes too.
- **Voice:** speech is turned into text by the speech service that comes with the TV.
- **Calendar:** read only on the TV and never sent to the AI. It comes turned off.
- **Your photos:** they go from your computer to your TV and nowhere else. The TV keeps a copy of each one in the size of its screen, without the data on
  where and when it was taken. Other apps on the TV cannot read them.
- **Notes:** they stay on the TV. They go to the AI company if you ask the AI a question about them, or if you say a time in the note, such as "in 10
  minutes", because then the AI sets the timer. A "remind me" with a number in it, or said in a way the TV does not know, goes to the AI too.
- **Weather and tide:** the chosen city goes to Open-Meteo.
- **Holidays and money:** if you turn those lines on, the letters of your country go to [Nager.Date](https://date.nager.at/) and the ones of its money to
  [AwesomeAPI](https://docs.awesomeapi.com.br/) or [Exchange Rate API](https://www.exchangerate-api.com). Brazil's holidays are already in the app.
- **Finding your city:** only when no city was chosen yet, or when you ask for it, the TV contacts [GeoJS](https://www.geojs.io/), which guesses the
  city from your internet address. No GPS and no street address.
- **New versions:** once a day the TV downloads a small file from this page, on GitHub, with the numbers of the newest versions. Nothing about you is
  sent. Turn it off in **Agent settings → Tell me about new versions**.
- **Your city in the news and in the assistant:** its name goes to Google News if you choose the **My city** topic, and to the AI company along with
  your questions. Turn the second off in **Agent settings → Use my city**.

Found a security problem? See [SECURITY.md](SECURITY.md).

## Limits

- Tested on a single device, with Android 11. For Android 8 and 13, Fire OS 7 and 8, Mac and Linux, the installer was only rehearsed with a
  simulated device.
- The translations were made by AI and were not reviewed by speakers of each language. The installer and this guide exist in English, French,
  Portuguese and Spanish.
- The voice in each language depends on the voices the TV has.
- The Mac and Linux installer passes the same rehearsals as the Windows one, but has not yet been used with a real TV.
- iPhone photos in the HEIC format have not been tried on a real TV yet, and need Android 9 or newer. JPG and PNG work on all.
- The city windows are drawings, not photos, and show your TV's time, not that city's.
- Only holidays for the whole country are shown, not the ones of a state or city. A few countries, such as India, are not in the list used.
- On other models, the remote's buttons may behave differently.
- The quiz questions are written by AI and may contain mistakes.
- The tide is an estimate. Do not use it to navigate.
- If the TV restarts or loses power, "turn off in X minutes" is dropped: the clock may come back wrong.
- The home screen is over the original project's 640 KB limit.

### Fire TV

- The Home button always opens Amazon's screen. The new screen tries to appear right after it, through Accessibility.
- Reports on similar programs differ from one another. On some models this may not work. If so, open **Home** from the list of apps.
- An Amazon update may turn this off. If that happens, open `INSTALL` again.
- The remote's microphone belongs to Alexa, and its button cannot be changed. In the **Agente** app, choose **Type** and write.

## For programmers

| Folder | What it is |
|---|---|
| [`launcher/`](launcher/) | The home screen, version 4.9.0, modified from [Clean Your TV](https://github.com/Gathin23/cleanyourtv) |
| [`assistant/`](assistant/) | The assistant, version 4.9.1 |
| [`weather/`](weather/) | Weather and tide, version 1.7.0, modified from Clean Your TV's Weather add-on |
| [`apks/`](apks/) | The three apps already built, which the installer uses |
| [`tools/`](tools/) | What the `INSTALL`, `CHANGE-KEY` and `UNDO` files run |
| [`tests/`](tests/) | The installer's rehearsals, with a pretend TV. GitHub runs them at every change |
| [`languages/`](languages/) | The translations, one file per language |
| [`theme/`](theme/) | The wallpapers and the screen setup shown in the photos |

The APKs in `apks/` come from this code. To build your own, with JDK 17 (`JAVA_HOME`) and Android SDK 34 (`ANDROID_HOME`):

```powershell
powershell -ExecutionPolicy Bypass -File tools\build.ps1
```

Build all three on the same PC: the timer and the calendar only accept apps with the same signature. For the same reason, if you already have the
ready-made ones, run `UNDO` before installing your own.

Want to help, even without programming? See [CONTRIBUTING.md](CONTRIBUTING.md).

## Credits and licence

Code under the [MIT licence](LICENSE).

- Launcher and wallpapers (`scenes` theme): [Clean Your TV](https://github.com/Gathin23/cleanyourtv), by Gathin and contributors.
- Weather: the Weather add-on, by [@Sumyabazar1](https://github.com/Sumyabazar1). Data: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).
- Outfit font: SIL Open Font License 1.1 ([text](launcher/FONT-LICENSE-OFL.txt)).
- Fluent Emoji icons: [licence](launcher/ICONS-LICENSE-FLUENT-EMOJI.txt).

Made with Claude Code. Netflix, YouTube, Gemini, NVIDIA, Fire TV and the other brands belong to their owners. This project is not connected to them.

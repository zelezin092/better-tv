# Changes

## 1.0.0 (December 2026: home screen 4.5.0, assistant 4.5.0, weather 1.6.0)

**New**
- Six more windows in the screensaver: São Paulo, New York, Toronto, Paris, London and Tokyo.
- Installer for Mac and Linux: `bash INSTALL.sh`. It passes the same tests as the Windows one, but has not been used with a real TV yet.
- The installer speaks French and Spanish too, following the computer's language.
- The home screen says when there is a new version. It can be turned off in the agent settings.
- In Arabic, the screens run from right to left.
- Numbered versions, on the [downloads page](https://github.com/zelezin092/better-tv/releases).
- Holidays and exchange rates follow the country of your city. They were always Brazil's before.
- The TV finds your city from the internet address, instead of starting in Recife. The city can be changed in the Weather app.
- News about your city in the panel under the clock, with the **My city** topic.
- The assistant knows your city: "news in my city" and "near me" work. It can be turned off in the agent settings.
- More devices: the installer now accepts Android TV and Google TV from Android 9 on, and Android 8 with home screen and weather only. Only the
  Xiaomi TV Stick 4K, 1st generation, was tested for real.
- A path of its own for Fire TV with Fire OS 7 and 8, not yet tested on a real device.
- Installer and guide in English too: `INSTALL`, `CHANGE-KEY` and `UNDO`.
- The assistant accepts typed questions, with the **Type** button, on Fire TV and where the microphone cannot be used.
- The assistant accepts keys from other AI companies: NVIDIA, Groq, OpenRouter, Cerebras, Mistral, OpenAI, DeepSeek and xAI. Only Gemini was
  used with a real key.
- Volume, opening apps, timers and notes work without the Gemini key.
- The project is in English now: folders, scripts and documents. The guide also exists in French, Portuguese and Spanish.
- `INSTALL`, `CHANGE-KEY` and `UNDO` speak Portuguese by themselves when Windows is in Portuguese, so `INSTALAR`, `TROCAR-CHAVE` and `DESFAZER`
  are gone.

**Fixed**
- City news came out empty or generic outside the country of the chosen language, such as Toronto with the TV in English. They now come from the
  edition of the city's own country.
- The installer broke an option and failed to install the assistant on Android 11 or newer.
- The installer said it would open the Gemini key site and did not.
- The assistant got stuck on devices with no speech voice installed.

# Changes

## 1.4.1 (December 2026: home screen 4.9.0, assistant 4.9.1, weather 1.7.0)

**Fixed**
- Assistant: a screensaver whose name was misheard, such as "Tokyo", could become the surprise. The other words that may have been heard are now tried too, and a name that matches no scene is said to be unknown.
- Assistant: the white ball that Android shows with the microphone button now has a drawing. Not yet seen with the real button.

## 1.4.0 (December 2026: home screen 4.9.0, assistant 4.9.0, weather 1.7.0)

**New**
- Your own pictures as the wallpaper and in the screensaver. Open `PHOTOS` on the computer to send them or to take them off the TV.
- Assistant: the look of the TV by voice, without AI: "Tokyo screensaver", "next wallpaper", "feed the fish", "start the fireworks", "play snake".

## 1.3.0 (December 2026: home screen 4.8.0, assistant 4.8.0, weather 1.7.0)

**New**
- Screensaver: an aquarium, with fish, plants and bubbles. In the settings, "Feed the fish": OK drops food and they come.
- Snake, steered with the arrows of the remote. It opens from the settings or from a button you choose, and keeps your best score.
- Assistant: "remind me to buy milk" is kept as a note on the TV, without the AI. With a time in it, it still goes to the AI, which can set a timer.

**Fixed**
- Assistant: a reminder kept as a note now says that the TV will not alert you.
- Assistant: the AI is told when the weather it reads is old, waits 12 seconds at most, and searches the internet when the weather app has nothing.
- Weather just before midnight is no longer called an old reading.
- Weather: a TV that starts before its Wi-Fi finds its first city in a minute or two. It could take ten.
- Settings: "Never" and "Off" were cut in some languages.
- Installer: wallpapers that did not arrive because the connection dropped are sent the next time. It asks before anything that would undo your settings.
- Installer: it says that debugging is off only when it is sure, and reminds you of it when it stops halfway.
- Installer: a TV that did not answer is no longer called a refusal.
- Installer: updating or undoing while our screensaver was on put the TV to sleep and off the network. The TV is now woken first.

## 1.2.0 (December 2026: home screen 4.7.0, assistant 4.7.0, weather 1.6.0)

**New**
- Screensaver: four faces for the clock: Classic, Stacked, Analogue and Flip.
- Assistant: the time, the date, the weather, the chance of rain, one sum, a coin and a die are answered at once, without a key and without AI, in every
  language.
- Assistant: while it listens, a line suggests something to say, and only what your TV can do.

**Fixed**
- Assistant: more ways of saying "remind me" no longer start a web search, in nine languages.
- Installer: on a TV that adds a warning to every answer, it said that the TV stopped answering. It still stops, but now shows what the TV said.
- `CHANGE-KEY`: it said that the assistant was not on the TV when the TV had not answered.
- Installer: a connection lost while an app was being installed looked like a refusal by the TV.

## 1.1.0 (December 2026: home screen 4.6.0, assistant 4.6.0, weather 1.6.0)

**New**
- Screensaver: with "Surprise me", another scene comes in by itself every 20 minutes. The time can be changed, or turned off.
- Screensaver: "At night" shows only a dim clock on black, at the hours you choose. It starts turned off.
- The New Year countdown also appears in the system screensaver. Not yet seen at the real hour on a TV.

**Fixed**
- Assistant: "remind me to take out the cake in 10 minutes" became a note that never warned, in every language but Portuguese. Now it sets a timer.
  Without a key it is kept as a note, and the assistant says that the key is missing.
- Assistant: notes and reminders no longer start a web search by themselves.
- Assistant: weather and date questions no longer wait for a web search, and one news source that fails no longer cuts the others short.
- Assistant: "Disney Plus" opens Disney+, and the microphone gives up when the speech service does not answer.
- The New Year countdown could be late or missed on a TV left on for days.
- Screensaver: city windows and a wallpaper that never changes move slowly, so they do not mark the screen.
- Installer and `UNDO`: a connection that dropped at the wrong moment could erase the home screen's settings or damage the list of accessibility
  helpers. Now both stop instead.
- Installer: if the TV drops the connection while you create the key, the installer connects again. If it cannot, it says so. Before, it blamed the
  assistant and could say debugging was off when it was still on.
- Installer and `UNDO`: only an answer that certainly came from the TV is used. An error of the connection is never kept or written as a setting, and
  they stop if another device answers at the TV's address.
- `UNDO` no longer says everything is back when the TV stopped answering halfway, and it keeps the copy of how the TV was until all the apps are removed.
- Installer: if the assistant could not be installed, opening `INSTALL` again left the home screen without the wallpapers.
- Installer for Windows: a downloaded program without Google's signature was refused, but still opened once when closing. Now it never runs.
- Installer: an interrupted download or extraction no longer leaves half of Google's program behind.
- Installer for Windows: it works in a folder with `[` or `]` in its name, and when opened from PowerShell 7.
- Installer: when it cannot write in its own folder, it says so and stops before touching the TV.
- Guide: when a note goes to the AI company, and that the city's name goes along in "near me" searches.
- Guide: how to keep `UNDO`'s memory when you download a new version.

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

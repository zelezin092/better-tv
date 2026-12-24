# Changes

## December 2026 (home screen 4.3.0, assistant 4.2.0, weather 1.4.1)

**New**
- More devices: the installer now accepts Android TV and Google TV from Android 9 on, and Android 8 with home screen and weather only. Only the
  Xiaomi TV Stick 4K, 1st generation, was tested for real.
- A path of its own for Fire TV with Fire OS 7 and 8, not yet tested on a real device.
- Installer and guide in English too: `INSTALL`, `CHANGE-KEY` and `UNDO`.
- The assistant accepts typed questions, with the **Type** button, on Fire TV and where the microphone cannot be used.
- The assistant accepts keys from other AI companies: NVIDIA, Groq, OpenRouter, Cerebras, Mistral, OpenAI, DeepSeek and xAI. Only Gemini was
  used with a real key.
- Volume, opening apps, timers and notes work without the Gemini key.
- The project is in English now: folders, scripts and documents. The guide and the installer also exist in Portuguese.

**Fixed**
- The installer broke an option and failed to install the assistant on Android 11 or newer.
- The installer said it would open the Gemini key site and did not.
- The assistant got stuck on devices with no speech voice installed.

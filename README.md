<div align="center">

<img src="src/main/resources/assets/aetherassist/icon.png" alt="AetherAssist Icon" width="84" />

# AetherAssist

**Client-side in-game AI ChatGPT assistant for Minecraft 26.3 (Fabric).**

[![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-22C55E?style=flat-square)](https://fabricmc.net/)
[![Loader: Fabric](https://img.shields.io/badge/Loader-Fabric%2026.3-FAFAFA?style=flat-square&labelColor=18181B)](https://fabricmc.net/)
[![Java 25](https://img.shields.io/badge/Java-25-18181B?style=flat-square)](#)
[![License: MIT](https://img.shields.io/badge/License-MIT-18181B?style=flat-square)](LICENSE)

*100% Client-Side (works on ANY server) · Live Game Context Aware · Built-in Offline Helper + Free Groq / Gemini / Ollama / OpenAI*

</div>

---

## Features

- **In-Game Monochrome AI Chat Screen (`K`)** — Clean, distraction-free dark overlay with scrollable history, live context bar, quick prompts, and built-in Settings tab (no manual JSON editing needed).
- **Private Client Commands (`/ask`, `/ai`)** — Ask questions straight from chat without leaving your game; replies are shown **only to you** and never sent to the server.
- **Live Minecraft Context Awareness** — Automatically reads your **held item, offhand item, targeted block/mob, coordinates, biome, dimension, and health** so you can ask *"What is this item?"* or *"Should I mine diamonds at this Y level?"*.
- **Works Out of the Box (Offline + Free Cloud + Local AI)**:
  - **Instant Offline Mode** — Built-in bilingual (EN/RU) Minecraft knowledge base (ore Y-levels, enchanting/Mending, brewing, Beacons, End/Elytra, Trial Chambers/Mace, live inspection) works with **zero setup**.
  - **Free Cloud AI Presets** — 1-click presets for **Groq** (`llama-3.3-70b-versatile`), **Google Gemini** (`gemini-2.5-flash`), **OpenRouter**, and **OpenAI** (`gpt-4o-mini`).
  - **100% Local & Private** — Built-in **Ollama** preset (`http://localhost:11434`).
- **Bilingual (`RU` / `EN`)** — Switch language directly inside the Settings tab.

---

## Usage

1. Install **Fabric Loader** and **Fabric API** for **Minecraft 26.3**.
2. Drop `aetherassist-0.1.0.jar` into your `.minecraft/mods` folder.
3. In-game:
   - Press **`K`** (configurable in Controls) to open the **AetherAssist** overlay.
   - Or run `/ask <your question>` in chat (for example: `/ask best Y level for diamonds`).
   - Open the **Settings** tab inside the overlay to pick a provider (`Groq`, `Gemini`, `Ollama`, `OpenAI`, `OpenRouter`) and paste your API key.

---

## Build From Source

Requires **Java 25**.

```bash
git clone https://github.com/Fameboyq/AetherAssist.git
cd AetherAssist
./gradlew build
```

The built mod JAR will be in `build/libs/`.

---

## License

MIT License © 2026 [Fameboyq](https://github.com/Fameboyq)

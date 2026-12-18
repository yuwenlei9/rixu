# Rixu （日序）

[中文](README.md) · **English** · [日本語](README.ja.md)

> Efficient, simple and reliable, and fun to customize — a fully customizable, offline-first daily planner.

Rixu combines tasks, countdowns, habits, diary, notes, calendar, Pomodoro timer and an AI assistant in one app, with layouts tailored for phone and desktop. Three design principles: **efficient** (capture in one step), **simple & reliable** (works offline, your data stays yours), **fun** (themes, companion, layout and plugins are all customizable).

Current version: **3.6.14** (build 30614, data schema v7)

## Screenshots

| Today | List | Habits |
|---|---|---|
| ![Today](screenshots/today.jpg) | ![List](screenshots/list.jpg) | ![Habits](screenshots/habit.jpg) |

| Settings | AI assistant | AI balance |
|---|---|---|
| ![Settings](screenshots/settings.jpg) | ![AI assistant](screenshots/ai-assistant.jpg) | ![AI balance](screenshots/ai-balance.jpg) |

| AI features | Desktop |
|---|---|
| ![AI features](screenshots/ai-features.jpg) | ![Desktop](screenshots/desktop.png) |

## Features

- **Today & tasks**: countdown hero on top, lunar strip, dual top tasks, tool shelf, compact task list. Quick capture with natural-language time parsing; list / timeline / kanban / true 2×2 quadrant / project views.
- **Countdowns**: Days Matter-style big numbers with colored day blocks, count-up streaks, recurring birthdays, templates, holiday countdowns, multi-timers linked to Pomodoro.
- **Calendar & lunar**: month/week views, offline Chinese lunar calendar (1900–2100), solar terms, traditional festivals, 2026–2027 statutory holidays; system calendar sync (Android) and ICS import/export (desktop).
- **Habits, diary, notes**: 365-day heatmap, no-guilt design (rest never resets streaks); mood/activity diary with photo wall; waterfall notes with checklists, doodles, voice notes.
- **Pomodoro & companion**: three dials, custom background and white noise; original 2D companion "Xiaoxu" with four expressions — image, colors, personality and lines fully customizable, nothing locked behind vitality.
- **AI assistant (BYOK)**: three-step setup (provider → key → test). Presets: DeepSeek, Zhipu, SiliconFlow, Qwen, Kimi, OpenAI, local Ollama, or any OpenAI-compatible endpoint. Natural-language task creation, auto-classification, plan generation, diary polish, assistant chat with intent detection (commands vs chat vs questions), full in-app actions with confirmation and undo, proactive care (optional), balance/usage tracking inside the AI page only, local chat history and AI logs, built-in self-check diagnostics.
- **Notifications (Android)**: alarm-grade reminders with ring/vibrate/full-screen (each can be turned off), Android 16 Live Updates / ColorOS Fluid Cloud for Pomodoro and timers, home-screen widget with countdown + today's tasks, switchable launcher icons.
- **Customization**: five themes plus 8 customizable color tokens, custom background/banner/companion image, free-edit layout on every page (order/size/visibility), bottom navigation you can rearrange, modules convertible to/from bottom pages, font size and list density controls, declarative plugins with per-item permissions.
- **Privacy & data**: offline-first, no account, no backend, no cloud sync. Export/import backup files with per-item merge; API keys stay local and are stripped from exports.

## Install

- **Android**: download `Rixu-*.apk` from Releases and install. The APK is self-signed and has no commercial code-signing certificate, so an "unknown source" / security prompt is normal; allow installation only for files downloaded from this repository's Releases. Overlay upgrades keep your data.
- **Windows**: download the NSIS installer from Releases (per-user install, shortcuts, uninstaller). The installer is unsigned, so a Windows SmartScreen security prompt is normal; after confirming the file came from this repository's Releases, choose "More info → Run anyway".
- **Web / try it**: open `src/index.html` in a browser — the whole app is a single HTML file.

## Build

See [docs/BUILDING.md](docs/BUILDING.md). The app source is a single HTML file (`src/index.html`); Android and Windows hosts wrap it in a WebView.

## Roadmap

macOS / Linux / iOS / HarmonyOS builds, PWA offline support, plugin script sandbox, more themes and companion packs.

## License

[CC BY-NC 4.0](LICENSE) © 2026 yun (yuwenlei9). Personal and other non-commercial use, modification, and sharing are permitted with attribution. **Commercial use is prohibited without the author's prior written permission**, including selling the software, offering it as a paid service, or incorporating it into a commercial product.

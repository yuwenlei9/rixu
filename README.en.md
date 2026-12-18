# Rixu （日序）

[中文](README.md) · **English** · [日本語](README.ja.md)

> Efficient, simple and reliable, and fun to customize — a fully customizable, offline-first daily planner.

Rixu combines tasks, countdowns, habits, diary, notes, calendar, Pomodoro timer and an AI assistant in one app, with layouts tailored for phone and desktop. Three design principles: **efficient** (capture in one step), **simple & reliable** (works offline, your data stays yours), **fun** (themes, companion, layout and plugins are all customizable).

Current version: **3.6.14** (build 30614, data schema v7)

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

- **Android**: download `Rixu-*.apk` from Releases and install (allow unknown sources if prompted). Overlay upgrades keep your data.
- **Windows**: download the NSIS installer from Releases (per-user install, shortcuts, uninstaller; unsigned, choose "Run anyway" in SmartScreen if shown).
- **Web / try it**: open `src/index.html` in a browser — the whole app is a single HTML file.

## Build

See [docs/BUILDING.md](docs/BUILDING.md). The app source is a single HTML file (`src/index.html`); Android and Windows hosts wrap it in a WebView.

## Roadmap

macOS / Linux / iOS / HarmonyOS builds, PWA offline support, plugin script sandbox, more themes and companion packs.

## License

[MIT](LICENSE) © 2026 yun (yuwenlei9)

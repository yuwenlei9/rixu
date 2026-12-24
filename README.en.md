<p align="center"><img src="docs/banner.svg" alt="Rixu" width="100%"></p>

<p align="center">
  <a href="https://github.com/yuwenlei9/rixu/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/yuwenlei9/rixu?style=flat-square&color=2563eb"></a>
  <a href="https://github.com/yuwenlei9/rixu/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/yuwenlei9/rixu/total?style=flat-square&color=10b981"></a>
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android%20%7C%20Windows%20%7C%20Web-44403c?style=flat-square">
  <img alt="Offline first" src="https://img.shields.io/badge/offline--first-no%20account-f59e0b?style=flat-square">
  <a href="LICENSE"><img alt="License CC BY-NC 4.0" src="https://img.shields.io/badge/license-CC%20BY--NC%204.0-78716c?style=flat-square"></a>
  <a href="https://github.com/yuwenlei9/rixu/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/yuwenlei9/rixu?style=flat-square&color=f5c542"></a>
</p>

<p align="center"><a href="https://github.com/yuwenlei9/rixu/releases/latest"><img alt="Download" src="https://img.shields.io/badge/%E2%AC%87%20Download-Android%20%2F%20Windows-2563eb?style=for-the-badge"></a></p>

# Rixu （日序）

[中文](README.md) · **English** · [日本語](README.ja.md)

> Efficient, simple and reliable, and fun to customize — a fully customizable, offline-first daily planner.

Rixu combines tasks, countdowns, habits, diary, notes, calendar, Pomodoro timer and an AI assistant in one app, with layouts tailored for phone and desktop. Three design principles: **efficient** (capture in one step), **simple & reliable** (works offline, your data stays yours), **fun** (themes, companion, layout and plugins are all customizable).

Current version: **3.6.16** (build 30616, data schema v7)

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

> All screenshots use sample data (labelled "示例数据" in-image) — no real tasks, countdowns or account balances; the AI balance shown is a demo value. See [docs/ASSETS.md](docs/ASSETS.md) for asset sources.

## Features

- **Today & tasks**: countdown hero on top, lunar strip, dual top tasks, tool shelf, compact task list. Quick capture with natural-language time parsing; list / timeline / kanban / true 2×2 quadrant / project views.
- **Countdowns**: Days Matter-style big numbers with colored day blocks, count-up streaks, recurring birthdays, templates, holiday countdowns, multi-timers linked to Pomodoro.
- **Calendar & lunar**: month/week views, offline Chinese lunar calendar (1900–2100), solar terms, traditional festivals, 2026–2027 statutory holidays; system calendar sync (Android) and ICS import/export (desktop).
- **Habits, diary, notes**: 365-day heatmap, no-guilt design (rest never resets streaks); mood/activity diary with photo wall; waterfall notes with checklists, doodles, voice notes.
- **Pomodoro & companion**: three dials, custom background and white noise; original 2D companion "Xiaoxu" with four expressions — image, colors, personality and lines fully customizable, nothing locked behind vitality.
- **AI assistant (BYOK)**: three-step setup (provider → key → test). Presets: DeepSeek, Zhipu, SiliconFlow, Qwen, Kimi, OpenAI, local Ollama, or any OpenAI-compatible endpoint. Natural-language task creation, auto-classification, plan generation, diary polish, assistant chat with intent detection (commands vs chat vs questions), full in-app actions with confirmation and undo, proactive care (optional), balance/usage tracking inside the AI page only, local chat history and AI logs, built-in self-check diagnostics.
- **Notifications (Android)**: alarm-grade reminders with ring/vibrate/full-screen (each can be turned off), Android 16 Live Updates / ColorOS Fluid Cloud for Pomodoro and timers, home-screen widget with countdown + today's tasks, switchable launcher icons.
- **Customization**: five themes plus 8 customizable color tokens, custom background/banner/companion image, free-edit layout on every page (order/size/visibility), bottom navigation you can rearrange, modules convertible to/from bottom pages, font size and list density controls, declarative plugins with per-item permissions.
- **Privacy & data**: offline-first, no account, no backend, no cloud sync. Export/import backup files with per-item merge (export is encrypted by default, with a passphrase-strength meter and double warnings for plaintext). API keys are stored in the OS keystore (Android Keystore / Windows DPAPI), bound to the endpoint host — changing the host clears the key and requires re-testing; custom endpoint hosts need first-use confirmation. The web build has no OS keystore and warns clearly before storing a key in plaintext. Keys are stripped from exports.

## Install

- **Android**: download `Rixu-*.apk` from Releases and install. The APK is self-signed and has no commercial code-signing certificate, so an "unknown source" / security prompt is normal; allow installation only for files downloaded from this repository's Releases. Overlay upgrades keep your data.
- **Windows**: download the NSIS installer from Releases (per-user install, shortcuts, uninstaller). The installer is unsigned, so a Windows SmartScreen security prompt is normal; after confirming the file came from this repository's Releases, choose "More info → Run anyway".
- **Web / try it**: open `src/index.html` in a browser — the whole app is a single HTML file.

## Permissions (Android)

| Permission | Purpose | When |
|---|---|---|
| Internet | Reach your configured AI endpoint / WebDAV | Only when you use AI or WebDAV; offline by default |
| Notifications | Task / countdown / note reminders | After you enable reminders |
| Promoted notifications | Pomodoro / timer Live Updates island | While a timer runs |
| Exact alarms | Alarm-grade on-time reminders | At your set reminder times |
| Full-screen intent | Full-screen ringing UI | When an alarm fires (ring/vibrate can be turned off) |
| Foreground service (media playback) | Keep white noise / ringing alive | While Pomodoro or ringing runs |
| Wake lock | Don't let ringing be cut by screen-off | While ringing |
| Vibrate | Reminder vibration | On reminder (can be turned off) |
| Boot completed | Restore scheduled reminders after reboot | After device restart |
| Calendar read/write | Write to the dedicated "日序" calendar as a backup reminder | Only if you enable calendar sync |

No contacts, location, SMS, call-log, camera or microphone permissions. Windows installs per-user without admin rights; the web version asks for browser notification permission only when you enable it. See [PRIVACY.md](PRIVACY.md) and [SECURITY.md](SECURITY.md).

### Download verification (SHA256)

Packages have no commercial code-signing (self-signed APK, unsigned Windows installer). Download only from this repo's Releases and verify the hash; do not install on mismatch:

| File | SHA256 |
|---|---|
| `Rixu-3.6.16.apk` | `f8e61550cb61214a5a1099e81d125cd8b9267a4ccc83c4586ec288a540f929fc` |
| `日序安装包.exe` (Windows installer) | `020c2d692d49d411d972d652268714f30421e33553055694984c62646b936e42` |

## Build

See [docs/BUILDING.md](docs/BUILDING.md). The app source is a single HTML file (`src/index.html`); Android and Windows hosts wrap it in a WebView.

## Roadmap

macOS / Linux / iOS / HarmonyOS builds, PWA offline support, plugin script sandbox, more themes and companion packs.

## License

[CC BY-NC 4.0](LICENSE) © 2026 yun (yuwenlei9). Personal and other non-commercial use, modification, and sharing are permitted with attribution. **Commercial use is prohibited without the author's prior written permission**, including selling the software, offering it as a paid service, or incorporating it into a commercial product. **Commercial licensing**: contact the author via this repository's Issues (title: "Commercial licensing"); no commercial right is granted until a written agreement is reached. **The name "日序"/"Rixu", the app icons, and the companion character "尤诺" (Xiaoxu) artwork are not licensed** — redistributed forks must use a different name and icon and must not imply endorsement.

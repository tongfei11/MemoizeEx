<p align="center"><img src="assets/icon.png" alt="MemoizeEx icon" width="96" height="96"></p>

<h1 align="center">MemoizeEx</h1>

<p align="center">
  <strong>English</strong> | <a href="README.zh-CN.md">简体中文</a>
</p>

An Android-focused, extended [Memos](https://github.com/usememos/memos) client based on [bgwastu/memoize](https://github.com/bgwastu/memoize).

## Features

- **Native Markdown editor** with syntax highlighting, formatting toolbar, smart list continuation, task checkboxes, and top-bar **Undo / Redo**
- **Markdown preview-style links**: hides raw syntax and URLs (`[Title](url)` displays as `Title`, `<url>` hides angle brackets), automatically fetches titles for bare URLs, and taps open a menu to edit, refresh title, or open in browser
- **Spaces & Views** for Memos 26.10+: create/edit Spaces with icons, filter notes by Space, unassigned, or saved server Views
- **Attachments, images & locations**: media grid, full-screen lightbox viewer, location picker, durable offline originals, and safe handling when Memos processes uploaded images
- **Visibility & sharing**: switch between Private, Protected, Space, and Public links with one-tap copy/share
- **Offline-first sync**: automatic local saves, background sync, local full-text search, hierarchical tag filtering, pinning, archiving, and version recovery
- **System integration**: Android home-screen widget, receiving text/media via system Share sheet, and Chinese UI localization
- **Flexible server support**: works with Memos 0.31 (`/api/v1`) and 26.10+ (`/api`) over both HTTPS and local HTTP

## Screenshots

### English (current baseline)

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshot-android-notes-dark.png">
    <img src="assets/screenshot-android-notes.png" alt="MemoizeEx notes list (English)" width="280">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshot-android-editor-dark.png">
    <img src="assets/screenshot-android-editor.png" alt="MemoizeEx Markdown editor (English)" width="280">
  </picture>
</p>

### 简体中文

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshot-android-notes-zh-dark.png">
    <img src="assets/screenshot-android-notes-zh.png" alt="MemoizeEx notes list (Chinese)" width="280">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshot-android-editor-zh-dark.png">
    <img src="assets/screenshot-android-editor-zh.png" alt="MemoizeEx Markdown editor (Chinese)" width="280">
  </picture>
</p>

## Install

Download the APK from [GitHub Releases](https://github.com/tongfei11/MemoizeEx/releases).

- **Requirements:** Android 13+ (API 33+)
- **Widget:** Includes a home-screen notes-list widget
- **Setup:** Open Settings and enter your Memos server URL (HTTPS or LAN HTTP) and access token

## Hardware Keyboard Shortcuts

When using a hardware keyboard on Android, line shortcuts map Ctrl to common editor actions:

| Shortcut | Action |
| --- | --- |
| Ctrl+Z / Ctrl+Shift+Z (Ctrl+Y) | Undo / Redo |
| Ctrl+] / Ctrl+[ | Indent / outdent |
| Alt+↑ / Alt+↓ | Move line up / down |
| Shift+Alt+↑ / Shift+Alt+↓ | Copy line up / down |
| Shift+Ctrl+K / Ctrl+L | Delete / select line |
| Ctrl+Enter / Shift+Ctrl+Enter | Insert line below / above |
| Tab / Shift+Tab | Indent / outdent selection or nest list at caret |
| Enter | Continue a Markdown list |

## Development

Requirements: JDK 21 and Android SDK (compileSdk 37.1, build-tools 37.0.0).

```bash
android/gradlew -p android assembleDebug
```

Run unit tests:

```bash
android/gradlew -p android testDebugUnitTest
```

## License

MIT — based on [bgwastu/memoize](https://github.com/bgwastu/memoize). See [LICENSE](LICENSE).

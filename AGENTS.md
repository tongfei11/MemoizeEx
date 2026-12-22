# Agent instructions

- Work directly on `main`. Keep commits signed and history linear; no branches or PRs.
- Ship small usable changes promptly. Do not follow TDD or add tests by default.
- Run only local checks relevant to the change; CI only builds and releases affected apps.
- Android checks may use an emulator or a real ADB device.
- Preserve native editing, composition, Undo/Redo, and existing user data.
- Keep documentation and tooling minimal.
- Increment default `memoizeVersionCode` (+1) and `memoizeVersionName` (`0.1.<versionCode>`) in `android/app/build.gradle.kts` on every Android code change before building an APK for installation.
- Copy user-facing build outputs (such as APKs) to `C:\Users\tongf\OneDrive\outputs\`, never the OneDrive root directory.

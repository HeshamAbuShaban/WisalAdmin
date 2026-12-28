# AGENTS.md — Wisal Admin (وِصال إشراف)

Instructions for any AI agent working in this repository.

## Mission

Keep the Android moderation app for **Wisal** small, Arabic/RTL-first, and honest about the API contract. It consumes the admin endpoints in the Wisal OpenAPI catalogue. It must never fake backend state or bypass moderation rules.

## Hard rules

1. **Never touch the backend, database or the server contract on your own.** Only use endpoints that exist in the OpenAPI catalogue (`docs/API.md`). If a needed endpoint does not exist (for example editing place data), report the gap and coordinate with the backend owner; do not invent a route.
2. **Never commit or print secrets.** No admin keys, tokens, test credentials, `local.properties`, keystores or screenshots with credentials.
3. **No AI/tool trace.** No `Co-Authored-By`, no mention of Buffy, Freebuff, CodeBuff, OpenCode or any model/tool in code, comments, docs, commit messages or screenshots.
4. **Do not delete or move user work.** Only remove obvious temporary artifacts you created.
5. **Arabic product copy, forced RTL.** Use logical start/end, not left/right.
6. **No fake data claims.** If you did not see it run, say so.
7. **Preserve the visual system.** Read `docs/VERIFICATION.md` and follow the existing theme/components. No purple gradients, emoji labels or generic Material demo looks.

## Engineering conventions

- Kotlin + Compose + Material 3, package `ps.wisal.admin`, minSdk 24, target 36.
- State in `AdminViewModel`; screens are stateless apart from local UI state.
- Defensive JSON parsing in `core/Models.kt`; never crash on missing keys.
- Pure logic (validation, geo, request bodies) lives in `core/AdminRules.kt` / `core/GeoRules.kt` with unit tests.
- ABI splits are intentional (`armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`, no universal APK).
- Run `./gradlew testDebugUnitTest assembleDebug --console=plain` before declaring work complete.
- If you change behavior, add or update a unit test.

## Build, verification and tooling (do not break these)

- **Never prefix Gradle commands with `ANDROID_HOME=...`**. `local.properties` already sets `sdk.dir`, and the environment has the SDK vars.
- **Do not use the heavy Android emulator by default.** For UI checks use, in order:
  1. `ANDROID_CLI_APKSIM=1 android apksim -- app/build/outputs/apk/debug/app-x86_64-debug.apk` (light, experimental; no Play services, camera, backgrounding or deep links; MapLibre's native libs may not render).
  2. `android preview list` / `android preview render` for Compose `@Preview` functions.
  3. Android CLI on an already-connected device/emulator: `android layout --pretty`, `android screen capture --annotate -o /tmp/shot.png`, `android input tap text=...`.
  4. A full emulator only for flows those cannot cover. Reuse an emulator that is already running; do not kill the user's process without asking.
- Use the official Android CLI skills when useful: `android skills list`, files under `~/.android/cli/skills/`.
- After a UI change: build + tests + actually run and look at the screen; state what was and was not verified.
- Keep temporary files and screenshots in `/tmp` (only add curated screenshots to `docs/screenshots/`).

## Useful entry points

| File | Why |
|---|---|
| `README.md` | build, ABI splits, CI, feature list |
| `docs/API.md` | admin endpoints actually used and unused ones |
| `docs/VERIFICATION.md` | what was verified manually and known limits |
| `docs/screenshots/` | curated screenshots |

## Definition of done

- Builds and all unit tests pass.
- No endpoint outside the OpenAPI catalogue is called.
- Errors are shown in clear Arabic, never a crash.
- No secrets, no fake claims, no silent scope expansion.

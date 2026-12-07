# Changelog

## 0.4.1 — Persistent call overlay (2026-12-07)

- Replaced the display-permission Activity imitation with a real non-focusable application overlay owned by a bounded microphone foreground service. Opening Phone no longer pauses its Activity owner and destroys capture.
- Kept the foreground-only Activity/assistant fallback when overlay service permission/start is unavailable. Protected screens can still hide overlays.
- Added an isolated call test lab with microphone-off preview, explicitly initiated microphone tests, simulated answer/decline/missed/disconnect events and duplicate triggers. Test actions cannot reach real call controllers or Tasker.
- Added KEEP_SCREEN_ON for the visible lab and active overlay; no permanent wake lock or lock-screen bypass.
- Added a compact waveform and paired controls, descriptive speech errors, phrase biasing where supported and bounded manual retry. Error 7 is reported as no recognition match.
- Added overlay/cleanup diagnostics, five presentation/error tests, and guards that interrupt tests on real call activity.
- VersionCode 5 / versionName 0.4.1. Debug build, lint and 16 unit tests pass. Pixel Android 17 testing verifies overlay persistence over the Phone dial pad and microphone start/stop; actual incoming-call and locked-screen tests remain pending.


## 0.4.0 — Independence (2026-12-07)

- Extended existing project after a source backup; retained package, debug signing identity, custom phrases and pairing token.
- VersionCode 4, compile SDK 37.0, target SDK 37.
- Native PHONE_STATE detection and temporary callbacks with conservative dual-SIM support.
- Native/Tasker/Hybrid modes and persisted per-episode capture/action ownership. No post-attempt retry.
- Public legacy Telecom answer/decline; explicit unsupported native speaker/silence controls.
- Native system-assistant triggers and notification fallback; microphone-free idle gesture.
- Opt-in experimental WhatsApp CallStyle filtering and app-created action intents; unsupported contracts remain detection-only.
- Pluggable offline speech interface, expanded multilingual defaults, confidence/ambiguity rejection and model diagnostics.
- Central cleanup stack and temporary app-ops observers; bounded session timeout.
- Offline TTS template/language, headphones option and caller-name exclusions.
- Material 3 settings cards, dynamic colors, day/night support, insets and microphone-level visualization.
- Redacted diagnostics, privacy controls and backup/transfer exclusions.
- Preserved 18 original harness assertions and added 11 JUnit tests. Debug assembly/lint/tests pass.
- Updated setup, architecture, research notes and device checklist. No release APK without signing configuration.

Real-call control, locked-screen behavior, offline accuracy/latency, microphone hardware, WhatsApp contracts and power use remain unverified. The Android 17 Pixel disconnected before installation.

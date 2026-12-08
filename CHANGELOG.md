# Changelog

## 0.4.5 — Listening recovery and diagnostics (2026-12-08)

- Retry rejected/unsupported commands and transient source/recognizer errors until the original session deadline; allow manual Listen again while active and guard callbacks by attempt generation. Unsupported actions never consume the action latch.
- Reconcile stale episodes and rebuild WhatsApp listener state from a complete snapshot, including no active incoming notifications. Preserve live/known ringing ownership.
- Add bounded private metadata traces for 20 call/test episodes, exact source-extraction failure reasons, timings/capture quality, and distinct voice/button action request outcomes. No audio/transcripts/caller identity.
- Add a debug-only current-versus-standard offline engine comparison while owner matching is off. Keep the automatic default and owner gate. Preserve genuinely low supplied-input scores as a conservative veto.
- Mirror configured-mode action capabilities in the sandbox. Remove “not now” from default decline phrases, migrating only an unchanged legacy default list.
- Initialize the window decor before system-bar appearance setup, fixing a cold-launch crash exposed by emulator instrumentation.
- VersionCode 9 / versionName 0.4.5. Personal voice threshold/models, native speaker support and no-confirmation behavior are unchanged.

## 0.4.4 — Single-utterance commands (2026-12-08)

- Removed repeat confirmation, its seven-second window and its state machine. Exact unambiguous final commands dispatch on the first utterance, including when usable confidence is unavailable or scores are all-zero placeholders.
- Retained rejection for low usable confidence, invalid scores, conflicting commands, negation and extra words. Optional owner/source checks, active-call validation, session deadline and the one-action-per-episode latch remain in place.
- Updated voice lab feedback, UI guidance, regression tests and native synthetic fixtures for single-utterance behavior. VersionCode 8 / versionName 0.4.4.

## 0.4.3 — Personal voice, dashboard and voice lab (2026-12-08)

- Replaced the settings-list landing page with a responsive Home dashboard and Home / Voice lab / Settings navigation. Added a focused four-step voice setup and clear primary actions.
- Direct Answer / utha le / call kaat do aliases work without a wake phrase by default. Existing aliases/token are preserved; an optional wake-prefix toggle remains.
- Added local speaker enrollment, held-out matching, private atomic no-backup fingerprint storage, check/disable/delete controls and cancellation on leaving or call interruption.
- Fixed setup interruptions losing completed samples: keep fingerprints in RAM across pauses/rotation. Added varied short phrases, phrase replacement, live audio level/clipping feedback and manual Finish with an eight-second limit. Fixed soft input being truncated to 40 ms; zero-placeholder recognition scores require a matching repeat instead of a volume-related error.
- Shared owned PCM supplies Android offline recognition and speaker matching. A synthetic supplied-input check fails closed if ignored by the recognizer; aligned word evidence or bounded matching-repeat confirmation controls uncertainty. Enabled owner matching is never bypassed by fallback.
- Voice lab displays current heard words, matched/rejected command and actual simulated task outcome. Lab text is RAM-only and clears when leaving. Added native synthetic-audio, profile, ringtone-negative and lab-trace tests.
- Requested device echo/noise effects when available; ringtone removal, owner-only activation and real noisy-call accuracy are not guaranteed.
- Added reproducible pinned native/model downloads with license notices, Android test APK compilation in CI and isolated emulator call tools. VersionCode 7 / versionName 0.4.3, experimental debug release.

## 0.4.2 — Locked call panel and command guard (2026-12-08)

- Added optional user-authorized Shizuku API/provider integration for fixed own-package permission setup and locked-call panel launch. One-shot UserServices stop after completion; no arbitrary command endpoint or credential dismissal.
- Added a restricted non-floating LockedCallActivity above secure keyguard. Start capture in onPostResume, fixing a lifecycle check that previously skipped listening in the locked panel. Report Starting separately from recognizer-ready callbacks.
- Require Acasia + exact command by default; reject unrelated speech/negation and competing hypotheses. Handle absent confidence with one bounded matching repeat. Disable the guard to allow bare commands with valid scores.
- Added twelve command/confirmation tests and redacted capture/rejection diagnostics. No voice enrollment, speaker identification or noise separation is implemented.
- Added delayed locked-screen sandbox tests and debug-only DUMP-protected ADB sandbox broadcasts. Real call controllers remain inaccessible from test actions.
- VersionCode 6 / versionName 0.4.2. Debug build, lint (0 errors / 23 warnings), 28 unit tests and Pixel secure-keyguard sandbox checks pass; actual call outcomes and noisy-speech accuracy remain unverified.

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

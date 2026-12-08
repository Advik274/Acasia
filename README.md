# Acasia 0.4.5 — Personal voice and a clearer call assistant

An experimental, open-source Android incoming-call assistant. Say **Answer**, **utha le**, **Decline** or **call kaat do** directly. No assistant name is required by default. Google Phone stays your dialer.

[Releases](https://github.com/Advik274/Acasia/releases) · [Build checks](https://github.com/Advik274/Acasia/actions) · [MIT license](LICENSE) · [Contributing](CONTRIBUTING.md)

## What changed

- Listening recovers after unsupported actions, rejected speech and transient source/recognizer failures until the existing deadline. Listen again can replace an active attempt; stale callbacks cannot dispatch into the next attempt.
- Recent diagnostics retain up to 20 call/test episodes with bounded, redacted attempt metadata, including engine, failure reason and voice/button action origin. No speech content or caller identity is retained.
- Debug builds can compare automatic, current supplied-audio (no fallback), and standard on-device recognition while personal voice matching is off. The automatic default is unchanged.
- Stale provider episodes are reconciled; WhatsApp reconnect rebuilds its active snapshot even when empty. Native-mode sandbox controls mirror Native capabilities.
- Removed the conversational default decline alias “not now”; only an unchanged legacy default list is migrated, preserving customized lists.

- A Home dashboard with readiness, quick actions and responsive layouts; Home / Voice lab / Settings navigation replaces the settings-list landing page.
- A voice lab showing **Heard → Command → Performed**, including command acceptance or rejection feedback. Test actions are simulated and cannot control a real call.
- Optional local voice enrollment: three consistent samples plus a held-out check. Save a fingerprint, check it, enable it or delete it. No enrollment audio is saved.
- One microphone input supplies Android offline recognition and, when enabled, speaker matching. Device echo cancellation/noise suppression are requested where supported. They do not guarantee ringtone removal.
- Direct English/Hindi/Hinglish aliases and conservative handling of uncertainty. Exact, unambiguous final commands act on the first utterance, including when confidence is unavailable. Low usable confidence and competing commands remain rejected.
- A dedicated emulator launcher and emulator-only incoming-call scripts, alongside the built-in sandbox.

## Start here

1. Install the debug APK from Releases over the previous locally signed Acasia debug release. Package/signing identity and saved aliases/token are preserved. CI debug signing is temporary; use the attached release APK for this installation.
2. Open **Settings** and grant phone, microphone and notification permissions. Enable Acasia and Cellular calls. Native Android mode works without Tasker where legacy Telecom APIs permit it.
3. Allow overlay above Phone. For the tested locked-screen launch path, start Shizuku and authorize Acasia in Settings. Its fixed permission/launch helper leaves secure keyguard enabled. It does not grant every permission or dismiss credentials.
4. Open **Voice lab**, tap **Start voice test**, then speak a saved phrase. See exactly what was heard, what matched and what the sandbox performed. No repeat confirmation is required. No second phone is needed. Controls mirror the configured mode; unsupported phrases do not consume the simulated action.
5. For personal voice matching, open **Set up my voice profile**. Wait for **Listening**, read each short phrase naturally, then tap **Finish sample** (eight seconds maximum). Use **Different phrase** if needed. Completed samples survive a pause/rotation in memory. After four accepted samples, tap **Use my voice profile for direct commands**. Use **Manage saved voice** to check, disable or delete it.

Install English (India) and Hindi (India) offline speech models through the device's speech service. Availability and automatic language switching depend on that service. Acasia creates only an on-device recognizer and has no INTERNET permission or cloud fallback. A recognizer's presence alone does not prove its language models are installed.

## Accuracy and boundaries

Voice matching estimates who spoke; it does not train or personalize Android's word recognizer. Short words, illness, distance, a loud ringtone and other speakers can cause misses. Similar/replayed voices can match. This is not device authentication or a guarantee that only the owner can trigger commands. [Voice behavior and evaluation](docs/VOICE-ACCURACY.md) explains the current evidence and limits.

The ringtone can physically enter the microphone. Hardware effects are best effort, and Google Phone Quick Phrases/another assistant may compete for capture. Real ringing/noisy speech accuracy has not been calibrated. Keep manual call controls accessible.

Native answer/decline use deprecated public Telecom APIs. A request is not proof of a successful call action. **Native answer does not automatically enable speaker.** Speaker/silence still need supported Tasker integration or Phone controls. [Advanced Tasker and WhatsApp setup](docs/ADVANCED-SETUP.md).

One ringing SIM with all others idle is required. Unknown/connected/multiple-ringing states fail closed. Call waiting, emergency calls, dual-SIM call control, actual WhatsApp contracts and other OEMs remain outside verified support. Execution is latched before dispatch; uncertain native actions are not retried via another route.

## Privacy and lifecycle

- Microphone off while idle. A verified incoming call or explicit sandbox/enrollment action is required.
- A hard 5–30-second call-session deadline bounds capture and retries. Dismissal, call end, screen-off, permission loss or owner disposal releases capture and observers. No permanent wake lock or idle microphone service.
- Voice lab words stay in RAM only while that screen is active and clear when leaving. Real-call transcripts are not shown or saved in diagnostics.
- A model-versioned 512-value voice fingerprint is stored in private no-backup storage. Delete it in voice setup. Audio buffers are discarded; no recordings, caller history, phone numbers or pairing tokens are logged.
- Redacted metadata for the last 20 call/test episodes stays in app-private diagnostics, with at most 96 events per episode. View/copy it under Settings → Diagnostics; Clear local diagnostics deletes it.
- Synthetic source-check WAV assets are bundled with the app, sent only into recognition, never played aloud, and removed from command results. They are not user recordings.

The overlay uses a bounded microphone foreground service. A restricted non-floating Activity handles the tested secure-keyguard route. Android/OEM security policies can still refuse or hide presentation. [Architecture](docs/ARCHITECTURE.md) · [Device checks](docs/DEVICE-TESTING.md) · [Security](SECURITY.md).

## Build and test

Package `com.acasia.calls`, versionCode 9, minSdk 31, target/compile SDK 37.0. Personal voice capture requires Android 13+ and a compatible supplied-audio on-device recognizer. Without owner matching, incompatible enhanced input can fall back once to standard offline recognition; an enabled owner gate is never bypassed.

Use JDK 17+, Gradle wrapper 9.3.1, AGP 9.1.1 and Build Tools 36.0.0:

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :app:testDebugUnitTest
```

The first build downloads the pinned Sherpa-ONNX runtime and CAM++ speaker model over HTTPS and verifies SHA-256. The app itself never downloads a model. For a fresh Android Studio import, run `:app:prepareVoiceRuntime :app:prepareVoiceModels` once before syncing if the generated local AAR is not yet available. Weights/native binaries are generated build dependencies, not committed source.

CI assembles both APKs, runs lint/unit tests and the 18 preserved Java harness assertions. Native device tests use synthetic speech and isolated profile storage; they do not enroll the device owner or control real calls. See the device report for executed checks; no Pixel Quick Phrases parity or measured false-activation rate is claimed.

For engine comparison, recovery behavior, diagnostics fields and manual acceptance tests, see [voice reliability](docs/VOICE-RELIABILITY.md). More retries give background speech additional chances to trigger an action; noise accuracy remains unmeasured.

For an isolated Windows emulator, see [emulator testing](docs/EMULATOR-TESTING.md). The release is an **experimental debug APK**, not a production-signed build.

Acasia source is MIT licensed. Runtime/model dependencies retain their Apache-2.0/MIT/BSD notices; see [third-party notices](THIRD_PARTY_NOTICES.md) and the APK's license assets.

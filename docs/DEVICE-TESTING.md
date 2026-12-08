# Device checks

## v0.4.5 — 2026-12-08

Local app/test APK assembly, 78 JVM tests and lint (0 errors / 42 warnings) passed. Seven injected-callback emulator integration tests passed: unsupported Native action followed by Answer, ERROR_CLIENT recovery with owner matching still required, more than three misses/rejections including low confidence and ambiguity, stale callbacks during a new attempt, manual restart of an active attempt, deadline cleanup/no late action, and persisted stale WhatsApp ownership yielding to a fresh cellular episode. These use isolated preferences and fake speech engines: no AudioRecord, real recognition, native speaker model, personal enrollment or real call action. The persisted-state case injects provider state; it is not a real kill/notification/cellular-call acceptance test.

The emulator initially exposed a cold-launch system-bar initialization crash. System-bar appearance is now applied after view attachment. A separate emulator startup/attach failure required restarting the app and freeing idle Gradle resources; the injected suite then passed. No automated physical-Pixel tests were run. Actual ringing/noise/language/locked-call outcomes remain for the owner; see VOICE-RELIABILITY.md.

## v0.4.4 — 2026-12-08

Removed the repeat-confirmation state machine at the owner's request. Exact unambiguous final commands now dispatch once, even without usable confidence. Local debug/test assembly, lint and 64 unit tests passed. Native test sources assert single-utterance owner acceptance and one recognizer attempt for the simulated action trace; no v0.4.4 physical-device test was run. Hands-on testing remains with the owner. Prior version results below are historical.

## v0.4.3 — 2026-12-08

Pixel 7 Pro, Android 17/API 37: versionCode 7 installed with the existing debug signature. Eight native integration tests passed using generated speech and isolated test profile storage: 512-dimensional embedding, atomic profile roundtrip/corruption/deletion, direct Answer with all three source markers, direct Decline, negative/extra-word/ringtone rejection, owner match with independent repeat, owner mismatch, and the lab's Heard/Command/Simulated action trace. Ringtone-only input may legitimately return no match; positive tests require actual recognition. These tests do not enroll the owner or control real calls.

Local debug/app-test assembly passed, 65 unit tests passed, and lint reported 0 errors / 42 warnings. Regression coverage includes soft processed audio, eight-second enrollment, preserving full input when no voiced frame is detected, clipping/quiet feedback and conservative handling of all-zero placeholder confidence. The new build is installed; further hands-on device testing was left to the owner at their request.

Manual acceptance checks: finish four varied enrollment phrases at normal volume; change a phrase; pause/rotate after an accepted sample and continue; inspect Voice lab Heard/Command/Performed for Answer, utha le and call kaat do; repeat once if prompted; verify unrelated speech does not act; try the delayed locked-screen sandbox, then dismiss and confirm the microphone indicator disappears. Real noisy/ringing-call accuracy and the new enrollment lifecycle UI remain unmeasured.

The earlier v0.4.2 lock-screen results below are historical evidence, not a new v0.4.3 locked-call verification.

## v0.4.2 — 2026-12-08

Device: Pixel 7 Pro, Android 17 / API 37. Installed versionCode 6 over the existing debug installation, preserving its signature/settings. Google Phone and the user's selected Google assistant were unchanged. Shizuku was running as shell UID 2000 and Acasia was authorized. The own-package permission setup reported success.

All checks below used the isolated TEST provider, not a cellular call. Before the microphone test, the screen was deliberately locked. No credentials were entered or lock settings disabled.

| Check | Observed result |
| --- | --- |
| Initially secure keyguard showing, input restricted | Passed |
| Shizuku launches restricted non-floating panel above keyguard | Passed: showing=true, inputRestricted=true, occluded=true; fresh episode diagnostic deviceLocked=true |
| Actual microphone access while locked | Passed: RECORD_AUDIO running plus recognizer ready/speech-onset callbacks |
| Audio capture not silenced by Android | Passed: active VOICE_RECOGNITION recording config, silenced=false |
| Original session deadline removes panel and releases capture | Passed: idle, no running Acasia mic app-op, keyguard unoccluded |
| Locked preview leaves microphone off | Passed |
| Deliberate power-button screen-off ends session | Passed: idle/mic off; app-op no longer running at the two-second check |
| Temporary USB stay-awake restored | Passed: original value 0 |

An initial RESUMED lifecycle check inside onResume skipped session startup. Starting in onPostResume corrected it. A dedicated non-floating manifest Activity now owns locked presentation. The UI reports Starting until the recognizer's ready callback; a launch request alone is not treated as microphone proof. Raw audio, transcripts and private screenshots were not committed.

Debug build and lint passed (0 errors, 23 warnings); 28 JUnit tests passed. Twelve new tests cover exact wake phrases, negation/unrelated speech, Hindi aliases, partial/absent/invalid confidence, competing hypotheses and bounded repeat confirmation. The original 18 harness assertions are preserved and run by CI.

### Reproduce without a second phone

Open the call test lab, choose **Locked-screen test in 8 seconds + microphone**, then press power to lock. Start/authorize Shizuku first for automatic launch on this Pixel. The microphone-off variant only previews the panel. Say **Acasia answer**; if confidence is unavailable, repeat the same wake-command when prompted. Only sandbox state changes.

For a developer with an authorized ADB connection, the debug APK also provides signature-DUMP-protected sandbox broadcasts:

```text
adb shell am broadcast -n com.acasia.calls/.DebugCallReceiver -a com.acasia.calls.DEBUG_PREVIEW
adb shell am broadcast -n com.acasia.calls/.DebugCallReceiver -a com.acasia.calls.DEBUG_MIC
adb shell am broadcast -n com.acasia.calls/.DebugCallReceiver -a com.acasia.calls.DEBUG_STOP
```

The receiver exists only in src/debug; it never exposes real call controls and requires android.permission.DUMP, which ordinary third-party apps do not hold. DEBUG_MIC starts actual on-device recognition for the bounded sandbox session. End it with DEBUG_STOP or the panel's Dismiss button.

### Still unverified

Real incoming-call capture contention (including Google Phone Quick Phrases), native answer/decline outcome and speaker routing, locked real-call transitions, noise accuracy, bilingual model quality, other OEMs and battery use. The user's earlier screenshot establishes an incoming-call overlay after unlock and ambiguous recognition feedback, not a measured root cause or speech score. Test results above must not be extrapolated into perfect recognition or successful real-call control.

## v0.4.1 device checks — 2026-12-07

Device: Google Pixel 7 Pro, Android 17 / API 37. The existing v0.4.0 installation was upgraded to versionCode 5 / versionName 0.4.1 with its existing debug signing identity. Google Phone remained the default dialer; the user's selected Google assistant was not changed.

Tests were performed using the clearly labeled in-app sandbox. No outgoing or real incoming cellular call was placed or controlled. No raw audio or transcripts were saved. Device screenshots and raw diagnostic dumps are not published because they can contain private information.

| Device assertion | Result |
| --- | --- |
| Microphone-off preview starts its bounded overlay service | Passed |
| Preview does not acquire RECORD_AUDIO | Passed |
| Overlay remains visible above Google Phone's dial pad | Passed |
| Visible overlay has KEEP_SCREEN_ON | Passed |
| Service survives Google Phone becoming foreground | Passed |
| Explicit stop/dismiss ends the overlay service | Passed |
| Explicit sandbox microphone test acquires RECORD_AUDIO | Passed |
| Capture continues after switching to Google Phone | Passed |
| Microphone-test overlay remains visible above Phone | Passed |
| Stopping the sandbox releases RECORD_AUDIO | Passed |
| Stopping removes the overlay window | Passed |
| Session timeout stops the foreground service | Passed |
| Timeout removes the overlay window | Passed |
| No active microphone remains after timeout | Passed |

Evidence used: targeted Android service dumps, the named overlay window's visible/KEEP_SCREEN_ON flags, and RECORD_AUDIO app-ops running state before/during/after the sandbox session. A foreground service alone was not treated as proof of visible UI or actual capture. A temporary USB stay-awake setting was used during development and restored; the app's visible lab/overlay windows manage their own keep-screen-on flag.

Local validation: debug assembly and Android lint passed (0 errors, 20 warnings); 16 JUnit tests passed. The five new tests cover overlay permission requirements, service ownership across Activity pauses, test-action isolation and speech error/retry policy. Existing command and lifecycle tests are preserved.

## Not established by these checks

- Rendering above Google Phone's actual incoming-call screen, which may apply different security policies than its dial pad.
- Native Telecom answer/decline outcomes, call waiting, real dual-SIM calls, or real WhatsApp notification actions.
- Locked-screen display, speech accuracy in a ringing/noisy environment, confidence-score availability and real-call microphone contention.
- Real permission-revocation delivery, OEM behavior or battery/latency profiling.

The simulator eliminates the need for a second phone for UI, optional speech and session-cleanup iteration. It does not replace a real call or an emulator cellular-call test for platform call-control validation.

# Acasia 0.4.0 — Independence

Offline incoming-call assistant, extended in the existing project. Package `com.acasia.calls`, versionCode 4, compile SDK 37.0, targetSdk 37, minSdk 31. Google Phone remains the dialer.

Debug compilation, lint (0 errors / 18 warnings), 11 JUnit tests and all 18 original harness assertions pass. The Pixel reported Android 17/API 37 but disconnected before v0.4 installation. Real-call behavior and power use remain unverified.

## Open-source project

[GitHub repository](https://github.com/Advik274/Acasia) · [Releases](https://github.com/Advik274/Acasia/releases) · [Build checks](https://github.com/Advik274/Acasia/actions)

MIT licensed; see [LICENSE](LICENSE), [contribution guide](CONTRIBUTING.md), [security guidance](SECURITY.md) and [third-party notices](THIRD_PARTY_NOTICES.md). Source history includes the saved v0.3 baseline and v0.4 Independence. Tags and release notes identify versions without inventing earlier commit history. CI builds the debug APK and runs lint and tests. CI debug signing keys are temporary; use the published local debug APK to preserve the current installation signature.

## Install and native setup

1. Install `app/build/outputs/apk/debug/app-debug.apk` over v0.3. Package, debug signing identity, saved aliases and pairing token are preserved. Uninstalling erases settings.
2. Open Acasia once. Enable Acasia and Cellular calls. Select Native Android and save the mode.
3. Grant microphone, phone-state and answer-call permissions. Enable notifications for the manual fallback.
4. Optionally select Acasia as the default digital assistant. This replaces the assistant, not Google Phone.
5. A selected/bound assistant can request a voice window during ringing. Otherwise tap the incoming notification. Optional display permission allows an activity launch where Android permits it. Locked-screen/background display can still be refused.
6. Check Diagnostics and installed offline languages. Test manual controls on ordinary incoming calls before voice controls. Keep Google Phone accessible.

## Modes and controls

| Mode | Detection | Action route |
| --- | --- | --- |
| Native Android | PHONE_STATE plus per-SIM verification | Legacy public Telecom answer/decline |
| Tasker | Authenticated Tasker triggers | One authenticated broadcast |
| Hybrid | Native and Tasker triggers | Native where available; Tasker for unavailable actions |

Shared episode ownership prevents duplicate windows/capture/actions. Dismissal and timeout do not restart capture on duplicate ringing events. Verified end/idle resets the episode. Execution is persisted before dispatch. There is no automatic fallback after an action has been attempted, including an uncertain native result.

Native answer/decline use deprecated public Telecom APIs with ANSWER_PHONE_CALLS. Android may refuse them; “requested” does not mean success. Native Google Phone speaker routing and ringtone silence are unavailable; use supported Tasker actions or Phone. No privileged permission, hidden API, accessibility automation or lock-screen bypass is used.

Dual SIM is accepted only with one RINGING subscription and all others IDLE. Connected calls, multiple ringing calls, unknown states and missing permissions fail closed. Legacy Telecom cannot atomically target a subscription. Call waiting, simultaneous cellular/VoIP calls and emergency calls are outside verified support.

## Optional Tasker setup

Retain existing v0.3 profiles. Choose Tasker or Hybrid. Copy the private token into %ACASIA_TOKEN; initialize %ACASIA_RINGING to 0. Keep the token private and clear the clipboard after pairing.

On Phone Ringing, set %ACASIA_RINGING to 1. Send Intent action `com.acasia.calls.START`, package `com.acasia.calls`, class `com.acasia.calls.ListenActivity`, target Activity, extra `token:%ACASIA_TOKEN`. Optional `caller:%CNAME` must be the current caller. Alternatively use START_ASSISTANT under the same action prefix, target Broadcast Receiver, class empty, when Acasia is the selected assistant. Do not send both.

On Phone Idle and Offhook, set %ACASIA_RINGING to 0 and send `com.acasia.calls.STOP`, package Acasia, target Broadcast Receiver, class empty, with the token extra.

Receive ANSWER, DECLINE, SPEAKER, SILENCE under prefix `com.acasia.calls.` in separate Tasker profiles. Check the token, %ACASIA_RINGING and actual current ringing immediately before acting. Map to Take Call; End Call; Take Call then speaker only after success; Silence Ringer. Begin with Flash-only tasks. Never end a connected call. Tasker itself must reliably verify ringing.

## WhatsApp experimental setup

Enable WhatsApp calls and grant notification access in system settings. This is an optional broad Android permission. Acasia filters exact WhatsApp/WhatsApp Business packages before examining call metadata. Other apps and ordinary messages are ignored.

Only CATEGORY_CALL + CallStyle + explicit incoming type is accepted (Android 14+). Voice/video/caller come from metadata. Answer/decline use explicit PendingIntents created by that WhatsApp package. Missing actions leave detection-only support with controls disabled. Unknown styles, missed and ongoing call notifications do not start capture.

Update/removal, ambiguity, listener disconnection, dismissal and timeout end capture. Removal alone cannot distinguish answered/declined/missed outcomes. Actual WhatsApp contracts are unverified; metadata/actions may be absent, redacted, canceled or require unlocking. No labels or screen coordinates are guessed. WhatsApp uses internet; Acasia has no INTERNET permission.

## Offline voice and announcements

Install English (India) and Hindi (India) offline models through the installed recognizer's settings. Model management varies by device. Check installed offline languages queries support without recording. Recognizer presence alone does not prove a model is installed. Test with data/Wi-Fi off and cellular reception enabled.

Only createOnDeviceSpeechRecognizer is used through SpeechEngine. English/Hindi and best-effort automatic switching are selectable. No cloud fallback, bundled third-party model or LLM. Commands require exact normalized aliases, confidence at least 0.65 and no conflicting confident hypothesis. Missing/low/invalid confidence means no automatic action; use manual controls.

Edit/delete/save/reset phrases in settings; the text test never opens the microphone. Existing customized v0.3 aliases remain; reset loads expanded v0.4 defaults.

Announcements use installed non-network TTS, a {caller} template, language setting, headphones option and caller-name exclusion list. Native cellular caller names are unknown without Tasker metadata; no contacts/call-log permission is requested. WhatsApp names stay in memory. Audio focus is transient; TTS stops before listening. Focus refusal skips announcement. Headphones-only checks device presence, not guaranteed final routing: verify actual output.

## Architecture and privacy

CellularCallProvider/PhoneStateReceiver handle event detection. CallStateMonitor registers temporary callbacks per SIM. WhatsAppCallProvider filters notification metadata. CallSessionManager persists episode/open/action ownership. CallSession/SessionPolicy implement IDLE → RINGING → ANNOUNCING → LISTENING → EXECUTING → CLEANUP → IDLE.

CleanupStack releases microphone, TTS/focus, timers, receivers, app-ops observers and call/subscription listeners exactly once, continuing after a release failure. NativeCallController/TaskerBridge select one route. SpeechEngine is replaceable. SettingsRepository, PermissionManager and DiagnosticsManager keep local settings and bounded redacted status. Assistant service/session classes provide optional system-managed UI. Normal assistant gestures show an idle panel without capture.

No idle microphone, recurring polling, permanent wake lock, unnecessary foreground service, network permission or stored audio. Android can keep selected services resident. Diagnostics retain latest event source, state, action category, error/outcome and microphone status only; no transcripts, caller history, numbers or token logs. Clear locally in Privacy. Private preference backups/device transfer are disabled.

## Troubleshooting

No panel: check first launch, permissions, native mode and assistant selection; use the notification fallback. Android can block automatic locked-screen display.

No speech/action: check offline models, microphone contention, exact phrases, confidence and current ringing state. Some recognizers omit confidence, requiring manual buttons. Errors release capture without cloud retry.

No WhatsApp detection: opt-in, access and explicit incoming CallStyle are all required. Unsupported formats are ignored. Force-stopped apps must be opened once again.

Native silence/speaker: use supported Tasker actions or Google Phone. See [research decisions](research/README.md).

## Build and results

Use JDK 17+, Gradle wrapper 9.3.1, AGP 9.1.1, SDK Platform 37.0 and Build Tools 36.0.0. The locally installed official platform archive was checksum verified.

```powershell
.\gradlew.bat :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. No v0.4 release APK is generated without release signing configuration; old release artifacts are not v0.4 deliverables.

2026-12-07: compilation passed, lint 0 errors / 18 warnings, 11 JUnit tests passed. Preserved Java harnesses passed 18 assertions separately with javac --release 17 -encoding UTF-8. Tests cover commands/confidence/ambiguity, dual-SIM snapshots, duplicate episodes, fallback selection, notification filtering and cleanup failure isolation/idempotence. They do not simulate Android binder delivery, hardware or real-call outcomes. Warnings include inherited hardcoded strings, context ownership and pinned versions; no lint baseline hides errors.

## Pending device checklist

- Upgrade v0.3 preserving aliases/token; startup, dynamic colors/day/night, Google Phone default.
- Assistant gesture while idle: microphone off.
- Native mode without Tasker: ordinary incoming call, manual/voice answer and decline, missed call and caller disconnect; verify outcomes in Phone.
- Locked/unlocked, screen off, battery saver, permission revoked/missing, recognition error and timeout: verify microphone indicator and resource release.
- Dual SIM: one ringing/other idle accepted; two ringing, connected second SIM and unknown state refused. Keep call waiting disabled.
- Hybrid duplicate native/Tasker triggers: one window, capture and action.
- Offline English/Hindi/Hinglish, confidence behavior, TTS separation and actual headphone routing.
- WhatsApp voice/video, messages, update/removal, absent/canceled actions, multiple calls and listener revocation.
- ADB app-ops RECORD_AUDIO, audio/callback/service state and idle CPU/battery. Profiling remains outstanding.

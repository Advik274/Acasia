# Acasia v0.3 — event-driven offline incoming-call assistant

Source prototype based on v0.2; Android builds have been verified, but device behavior remains unverified by these build checks. Google Phone remains the default dialer. No INTERNET permission, no root, no Shizuku, no bootloader changes. Uses Android's on-device speech service and optional installed non-network TTS voice. Initial model installation and Gradle dependency downloads may require internet. No speech models are bundled; strict offline operation must be tested on the actual device with Wi-Fi/mobile data disabled. Do not use airplane mode for cellular call testing unless cellular service remains available.

## Build
Open this directory (the one containing `settings.gradle`) in Android Studio. Install Android SDK Platform 35, SDK Build Tools 36.0.0, and JDK 17 or newer. The project uses AGP 9.1.1 and includes the Gradle 9.3.1 wrapper; no separate Gradle installation is needed. Sync Gradle and select Build > Build APK(s), or run the following from this directory in Windows PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
```

On macOS/Linux, use `./gradlew :app:assembleDebug`. Output: `app/build/outputs/apk/debug/app-debug.apk`. Use the wrapper rather than a globally installed Gradle 8.9, which is incompatible with the current AGP version. Android 17 compatibility is a target, not a verified claim. SDK 35 is retained from the prototype.

For debug/release assembly plus lint, run `.\gradlew.bat :app:build`. APK assembly alone does not run lint. The release APK is unsigned; use the signed debug APK for local testing.

## First launch
Grant microphone and phone-state permission. Optionally grant display over other apps to support permitted background activity launch. The UI is a Material 3 floating dialog activity, not a TYPE_APPLICATION_OVERLAY window. Android may hide it behind Google Phone or refuse to launch it while locked; no restrictions are bypassed. Configure English (India), Hindi (India), or Hinglish (best-effort on-device language switching). Install matching offline recognition and TTS models through the system speech settings. Enable announcements only if desired; choose a template containing {caller}. Save. Use text-only command test without microphone. Copy pairing token and clear clipboard after putting it in Tasker.

## Tasker configuration (manual; no import XML fabricated)
Keep all existing Google Phone defaults. In Tasker enable required phone permissions and profiles. Create global variables `%ACASIA_TOKEN` (paste private token) and `%ACASIA_RINGING` (initially 0). Never share the token or include it in debug logs or exported profiles. This is a shared-secret bridge, not a signature-authenticated plugin.

### Ringing profile
Event > Phone > Phone Ringing. Task:
1. Variable Set `%ACASIA_RINGING` to `1`.
2. Send Intent: Action `com.acasia.calls.START`, Package `com.acasia.calls`, Class `com.acasia.calls.ListenActivity`, Target Activity, Extra `token:%ACASIA_TOKEN`, optional Extra `caller:%CNAME` (verify that Tasker supplies the current caller name, otherwise omit). Leave other fields empty. Do not launch manually outside a real incoming call; Acasia rejects that.

### End profiles
Create separate Phone Idle and Phone Offhook events, each with these actions:
1. Variable Set `%ACASIA_RINGING` to `0`.
2. Send Intent: Action `com.acasia.calls.STOP`, Package `com.acasia.calls`, Target Broadcast Receiver, Extra `token:%ACASIA_TOKEN`. Leave Class empty; receiver is dynamically registered only during the dialog.
Acasia registers a temporary `TelephonyCallback.CallStateListener` and a subscription-change listener only while the UI is active. It checks the current state when starting, when notified, before speech/command actions, and before dispatch; no recurring timer or polling. Both listeners are unregistered on closure. For safety v0.3 refuses to start when zero or more than one SIM subscription is active or phone state is unavailable. Call waiting and simultaneous calls are not supported; disable automation for those scenarios. It also stops on pause, dismiss, timeout (18 seconds), and command dispatch. A recognition result/error releases the recognizer even if the manual buttons remain visible.

### Command profiles
Create four Event > System > Intent Received profiles. Actions and mappings:
- `com.acasia.calls.ANSWER` → Take Call
- `com.acasia.calls.DECLINE` → End Call
- `com.acasia.calls.SPEAKER` → Take Call, then Speakerphone On if answer succeeds
- `com.acasia.calls.SILENCE` → Silence Ringer
For each task first Stop unless `%token` exactly equals `%ACASIA_TOKEN` and `%ACASIA_RINGING` equals `1`. Use Tasker's current call-state check if available to ensure the call is still ringing immediately before any control action. Do not use End Call on a connected call. Start with Flash only rather than real call actions; verify mapping and token rejection. Then replace Flash with real actions, one at a time. Tasker support and permissions vary by Android version. Speaker routing in particular may fail. Never use on emergency calls. If the installed Tasker cannot reliably verify current ringing state, leave real actions disabled.

## Optional native assistant experiment (new in v0.3)
Use the original Tasker activity configuration above first. The native route is optional; it compiles as part of the APK but has not been device-tested in this verification. In Acasia, tap Open default assistant settings, then select Acasia as the digital assistant. This replaces the current assistant, not Google Phone. If unavailable, choose the original assistant again and use the activity route.

To test the native route, change **only** the Ringing profile's Send Intent to: Action `com.acasia.calls.START_ASSISTANT`; Package `com.acasia.calls`; Target Broadcast Receiver; Extra `token:%ACASIA_TOKEN`; optional Extra `caller:%CNAME`; Class empty. Do not send both START and START_ASSISTANT. The selected VoiceInteractionService receives the authenticated broadcast, validates ringing, and requests a system voice-interaction window. The same call session controller manages speech, buttons and cleanup. Keep existing STOP and command profiles. The bridge is registered only after Android binds the selected assistant; if not ready, the broadcast can be lost. The existing activity route is the fallback.

Normal power-button/assistant-gesture invocation displays an idle panel and never opens the microphone. The role service requests disabling screen/assist context capture. No hotword service or general dictation is included; the mandatory recognition-service metadata points to a non-default, fail-closed component that returns an error to external recognition requests without recording. Actual call recognition uses `createOnDeviceSpeechRecognizer`, not that component. Role qualification and effects on other voice-input apps must be checked on the device. No `TYPE_APPLICATION_OVERLAY` or privileged audio access is used. The native session is a system assistant window and may obscure the Phone UI or be blocked while locked. Return to your existing assistant if the prototype interferes with normal use.

## Test checklist (device tests not performed)
- Policy harness: `javac -d /tmp/acasia-tests app/src/main/java/com/acasia/calls/CallGate.java tests/CallGateTest.java` then `java -cp /tmp/acasia-tests com.acasia.calls.CallGateTest` (8 tests passed). These tests cover pure policy, not platform callback delivery.
- Text command harness: `javac -d /tmp/acasia-tests app/src/main/java/com/acasia/calls/Commands.java tests/CommandsTest.java` then `java -cp /tmp/acasia-tests CommandsTest` (10 tests passed during source development).
- With data/Wi-Fi off but cellular service on, have another phone call your Pixel. Test each language independently and then mixed language. Verify offline speech models work without network. Check caller announcement with local voice, unknown caller, and disabled announcements.
- Check microphone privacy indicator before incoming call, during listening, and after answer/reject/miss/dismiss/timeout/manual Google Phone answer. No recording outside verified ringing is intended. Use buttons if speech is unavailable.
- Verify wrong or missing pairing token is rejected, duplicate trigger does not restart a session, and unknown or conflicting phrases cause no action.
- Repeat locked, unlocked, screen off, battery saver, and with Google Assistant quick phrases disabled if competing for mic. If Tasker cannot open a visible activity, use a Tasker notification/manual launch while ringing, or leave automation disabled. No background microphone service is used. The optional assistant-role service can remain bound by Android, but it does not open a mic or register a telephony listener while idle.
- Verify role selection, normal assistant gesture with microphone off, and native Tasker trigger, then repeat with screen locked. Test no-mic idle state and ensure the session closes if the window hides or screen turns off. Verify callback unregistration after each exit.
- Confirm one active subscription works and two active subscriptions are refused; test permission revocation, missed call, manual answer and duplicate trigger. Do not enable call-control actions for call waiting.
- Verify Tasker call actions manually before enabling. Confirm default dialer remains Google Phone. Check real battery impact and Android 17 audio restrictions.

## Development verification
On 2026-12-07, `.\gradlew.bat :app:build` passed on Windows using Gradle 9.3.1, AGP 9.1.1, and JDK 23.0.2. Debug and unsigned release APKs were generated; lint reported 0 errors and 21 warnings. The debug APK passed `apksigner verify`. The full build initially failed on seven lint errors: two phone-state permission checks, three numeric layout-orientation constants, and two receiver registrations without explicit export flags on their older-Android branches. These were fixed with permission checks at the call sites, `LinearLayout.VERTICAL`, and AndroidX `ContextCompat.registerReceiver` with the exported flag required for the authenticated Tasker bridge.

The two existing pure-Java harnesses were compiled separately with `javac --release 17`: all 18 assertions passed (10 command, 8 call gate). The Gradle unit-test task currently has no test sources. No emulator, Pixel, microphone, or real-call tests were performed in this verification. The app still targets SDK 35 from the prototype; Android 17 runtime restrictions still apply.

## References
- Android call-state listener: https://developer.android.com/reference/android/telephony/TelephonyCallback.CallStateListener
- Android assistant service: https://developer.android.com/reference/android/service/voice/VoiceInteractionService
- Android assistant session: https://developer.android.com/reference/android/service/voice/VoiceInteractionSession
- AOSP assistant roles: https://source.android.com/docs/core/permissions/android-roles
- AOSP role qualification: https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/role/model/AssistantRoleBehavior.java

Android SpeechRecognizer: https://developer.android.com/reference/android/speech/SpeechRecognizer
Android RecognizerIntent: https://developer.android.com/reference/android/speech/RecognizerIntent
Android background launches: https://developer.android.com/guide/components/activities/secure-bal
Android 17 audio: https://developer.android.com/about/versions/17/changes/bg-audio
Tasker intents: https://tasker.joaoapps.com/userguide/en/intents.html
Tasker events: https://tasker.joaoapps.com/userguide/en/help/eh_index.html

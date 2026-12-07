# Android 17 research decisions

Reviewed 2026-12-07 before implementation. The Pixel reported Android 17/API 37. Public SDK 37.0 compiles the app. AOSP main is implementation evidence rather than proof of the exact Pixel build.

- [TelephonyRegistry](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/TelephonyRegistry.java): inspected dispatch/permissions. Acasia does not call the internal service. Downloaded source is retained locally and excluded from the public repository; the links identify upstream evidence.
- [TelecomServiceImpl](https://android.googlesource.com/platform/packages/services/Telecomm/+/refs/heads/main/src/com/android/server/telecom/TelecomServiceImpl.java): answer/end enforce answer-call permission and app-ops; silence requires privileged dialer/modify access. No privileged permissions requested.
- [TelecomManager](https://developer.android.com/reference/android/telecom/TelecomManager): deprecated answer/end remain public, without atomic subscription targeting. Modern connection APIs manage calls an app owns; they do not grant control of Google Phone. Actual effects require real-call tests.
- [PHONE_STATE](https://developer.android.com/reference/android/telephony/TelephonyManager#ACTION_PHONE_STATE_CHANGED) and [call callbacks](https://developer.android.com/reference/android/telephony/TelephonyCallback.CallStateListener): event wake-up plus temporary listeners and permission-checked snapshots. Unknown states fail closed.
- [Assistant service](https://developer.android.com/reference/android/service/voice/VoiceInteractionService), [session](https://developer.android.com/reference/android/service/voice/VoiceInteractionSession), [session service](https://developer.android.com/reference/android/service/voice/VoiceInteractionSessionService): keep system-bound idle work lightweight. Shared in-process ownership prevents duplicate capture across UI routes. A separate process would require IPC ownership design. Assist/screenshot context capture is disabled.
- [Background launches](https://developer.android.com/guide/components/activities/secure-bal): call events are not universal display exemptions. Selected assistant, permitted activity or notification tap are supported routes. No lock-screen bypass.
- [Android 17 audio](https://developer.android.com/about/versions/17/changes/bg-audio): visibility/while-in-use restrictions affect audio focus/playback. Capture is tied to resumed activity/visible assistant, without a mic foreground service. Android may deny it.
- [Notification listener](https://developer.android.com/reference/android/service/notification/NotificationListenerService), [CallStyle](https://developer.android.com/reference/android/app/Notification.CallStyle), [metadata](https://developer.android.com/reference/android/app/Notification): exact WhatsApp packages and explicit incoming metadata only. Public EXTRA_CALL_TYPE is API 34+. Use app-created action intents, without UI labels. Removal ends capture without proving outcome. Real WhatsApp contracts unverified.
- [SpeechRecognizer](https://developer.android.com/reference/android/speech/SpeechRecognizer), [RecognizerIntent](https://developer.android.com/reference/android/speech/RecognizerIntent): on-device creation only. Switching requires installed models/support. Model query does not record; missing confidence means no action.

## Engine comparison

Integration tradeoffs below are not measured Pixel benchmarks. No third-party engine/model is bundled.

| Engine | Fit | Follow-up |
| --- | --- | --- |
| Android on-device | Initial system integration without bundled models | Model/language/confidence vary; verify offline on Pixel. |
| [Whisper.cpp](https://github.com/ggml-org/whisper.cpp/blob/master/models/README.md) | Multilingual native Android path | Quantization/model/device affect RAM and latency; needs JNI/ABI/model lifecycle work and measurements. |
| [Sherpa-ONNX](https://k2-fsa.github.io/sherpa/onnx/android/index.html) | Offline Android streaming/keyword options | Choose/license/test Hindi/English model and native libraries. |
| [Vosk](https://alphacephei.com/vosk/models) | Project lists small English/Hindi models | Mixed-language quality and constrained vocabulary need testing. |
| Lightweight keywords | Possible fixed-command low-latency path | Needs accent/noise/negative examples and measured false activations. No LLM needed. |

[Dicio](https://github.com/DicioTeam/dicio-android) was reviewed as an open-source assistant reference. Its modular design does not establish control of another dialer. No assistant code was copied.

Actual Telecom effects, assistant eligibility/display, microphone release, audio focus, notification actions and battery impact require device evidence. Unit tests validate policy/cleanup rather than binder delivery or hardware; no measured RAM or power savings claimed.

## 0.4.1 overlay correction

The v0.4 Activity fallback closed in onPause, so foregrounding Google Phone destroyed the session. Merely granting display permission does not make an Activity an overlay. The correction uses the public TYPE_APPLICATION_OVERLAY window type and a non-focusable bounded microphone foreground service. A visible Activity or eligible selected VoiceInteractionService starts it; service startup exceptions retain a foreground fallback. No security restriction is bypassed.

[Microphone FGS requirements](https://developer.android.com/develop/background-work/services/fgs/service-types) and [while-in-use start exemptions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start) were checked. Android 17 [background audio restrictions](https://developer.android.com/about/versions/17/changes/bg-audio) require an appropriate foreground service for background audio. [Overlay windows](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#TYPE_APPLICATION_OVERLAY) are above ordinary Activity windows, but the OS or a protected app can hide them. The actual incoming-call screen may differ from the dial pad tested here.

[SpeechRecognizer error 7](https://developer.android.com/reference/android/speech/SpeechRecognizer#ERROR_NO_MATCH) is no recognition match. It does not establish the cause (silence, noise, contention or recognizer behavior); the app releases capture, gives a clear explanation and allows an explicit bounded retry. It does not silently use cloud recognition.

## 0.4.2 locked panel and speech guard — 2026-12-08

[Shizuku](https://github.com/RikkaApps/Shizuku) and the [official API guide](https://github.com/RikkaApps/Shizuku-API) provide user-authorized shell/root service execution. They do not universally grant signature permissions or guarantee OEM behavior. Acasia uses API/provider 13.1.5 and an authorized non-daemon UserService. It accepts fixed own-package operations only, validates launch episode shape and caller UID, bounds subprocess waits, and destroys the service after operation completion. It never dismisses keyguard, changes credentials or routes speaker audio.

[showWhenLocked](https://developer.android.com/reference/android/app/Activity#setShowWhenLocked(boolean)) and [turnScreenOn](https://developer.android.com/reference/android/app/Activity#setTurnScreenOn(boolean)) permit a resumed restricted Activity above keyguard. The secure lock remains in place. A distinct non-floating manifest Activity avoids relying on a runtime theme change to alter window classification. Listening starts at onPostResume; a RESUMED lifecycle check inside initial onResume could previously skip it. Pixel sandbox evidence combines secure keyguard state, actual app-op capture, recognizer callbacks and an active unsilenced recording configuration.

Speech biasing is advisory, not a constrained keyword engine. Exact wake/alias matching and confidence/alternative checks reduce some accidental commands but have no measured false-activation rate. Missing confidence requires one repeated matching wake-command within seven seconds and the original deadline. Voice identity and noise separation require separate work; see [voice accuracy](../docs/VOICE-ACCURACY.md).

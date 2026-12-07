# v0.4.1 device checks — 2026-12-07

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

# Tasker and WhatsApp setup

## Optional Tasker setup

Retain existing v0.3 profiles. Choose Tasker or Hybrid. Copy the private token into %ACASIA_TOKEN; initialize %ACASIA_RINGING to 0. Keep the token private and clear the clipboard after pairing.

On Phone Ringing, set %ACASIA_RINGING to 1. Send Intent action `com.acasia.calls.START`, package `com.acasia.calls`, class `com.acasia.calls.ListenActivity`, target Activity, extra `token:%ACASIA_TOKEN`. Optional `caller:%CNAME` must be the current caller. Alternatively use START_ASSISTANT under the same action prefix, target Broadcast Receiver, class empty, when Acasia is the selected assistant. Do not send both.

On Phone Idle and Offhook, set %ACASIA_RINGING to 0 and send `com.acasia.calls.STOP`, package Acasia, target Broadcast Receiver, class empty, with the token extra.

Receive ANSWER, DECLINE, SPEAKER, SILENCE under prefix `com.acasia.calls.` in separate Tasker profiles. Check the token, %ACASIA_RINGING and actual current ringing immediately before acting. Map to Take Call; End Call; Take Call then speaker only after success; Silence Ringer. Begin with Flash-only tasks. Never end a connected call. Tasker itself must reliably verify ringing.

## WhatsApp experimental setup

Enable WhatsApp calls and grant notification access in system settings. This is an optional broad Android permission. Acasia filters exact WhatsApp/WhatsApp Business packages before examining call metadata. Other apps and ordinary messages are ignored.

Only CATEGORY_CALL + CallStyle + explicit incoming type is accepted (Android 14+). Voice/video/caller come from metadata. Answer/decline use explicit PendingIntents created by that WhatsApp package. Missing actions leave detection-only support with controls disabled. Unknown styles, missed and ongoing call notifications do not start capture.

Update/removal, ambiguity, listener disconnection, dismissal and timeout end capture. Removal alone cannot distinguish answered/declined/missed outcomes. Actual WhatsApp contracts are unverified; metadata/actions may be absent, redacted, canceled or require unlocking. No labels or screen coordinates are guessed. WhatsApp uses internet; Acasia has no INTERNET permission.


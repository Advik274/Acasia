# Listening recovery and comparison

v0.4.5 keeps the existing automatic engine and optional owner matching. It does not claim improved real ringing/noise accuracy from a successful build or injected tests.

## Recovery

- An exact unsupported action, such as Silence in Native mode, is ignored without consuming the action latch. Listening restarts.
- Silence, non-command speech, low usable confidence and conflicting commands may retry until the original session deadline. Transient audio/client/source-check/busy errors retry with 0.5–2-second backoff. No three-retry cap or repeat-confirmation turn remains.
- Missing permission/language/model availability still requires correction. Listen again remains available during a live microphone-capable session, including while a recognizer is active; it cancels/replaces that attempt. A microphone-off preview cannot start capture through this button.
- Old listener generations cannot deliver results into newer attempts. Deadline, dismissal, screen-off and call/permission loss still stop the session; retries do not extend it.
- Stale persisted ownership is reconciled against provider state. Unknown cellular state is preserved conservatively. An unowned WhatsApp record cannot block a fresh verified cellular ring when its provider no longer reports ringing. Listener reconnect also reconciles an empty notification snapshot.

Continuous recovery means additional opportunities for background speech to trigger an action. Test negatives along with successful commands. The shared-audio engine still closes capture during batch processing, so speech during that gap can be missed.

## Engine comparison

In the debug APK, open Settings → Voice recognition → Debug engine comparison. Keep personal voice matching **off** for this comparison:

| Selection | Effective behavior |
| --- | --- |
| Automatic | Existing shared supplied-audio path on Android 13+, with one standard fallback if unsupported |
| Current supplied-audio | Shared capture with the synthetic spoken suffix; no standard fallback |
| Standard on-device | Android's normal on-device recognizer; no synthetic suffix |

Tap Save debug engine. A non-debug build ignores the comparison preference. An enabled owner gate always requires shared input; the standard option cannot bypass it. Trace events name the actual engine, so automatic fallback is visible.

Shared-input scores cover both the user and synthetic suffix. Genuinely low nonzero aggregate confidence is now retained as a conservative rejection signal. High aggregate confidence without aligned word evidence is still treated as unavailable command evidence. All-zero placeholder scores remain unavailable. This change can add false rejections; measure them rather than lowering thresholds speculatively.

## Redacted traces

Settings → Diagnostics → View recent call diagnostics shows the last 20 call/test episodes, up to 96 events per episode. Copy redacted diagnostics is an explicit clipboard action. Clear local diagnostics removes the history and latest-status fields.

The private history contains random episode identifiers, start timestamps, monotonic event offsets and attempt numbers; engine/language/owner configuration; captured/voiced duration and aggregate level/clipping; callback/source-check failure categories; available confidence/word evidence; speaker quality/similarity; policy reasons; retry scheduling; and voice/button action origin with request outcome. Field names are allowlisted, values are bounded machine tokens, and storage/decoding is bounded. No raw audio, recognized transcript, caller identity, number or pairing token is retained.

Source extraction differentiates no segments, too many segments, invalid marker selection, invalid aggregate scores and a missing expected suffix. A missing suffix does not prove Android ignored the supplied stream. A request/unverified outcome does not prove a real call changed.

The latest-status screen remains a summary, while the episode/attempt trace provides correlation. Standard recognition does not expose all raw capture metrics; absent metrics mean unavailable, not zero audio.

## Owner acceptance checklist

The injected emulator tests use callbacks with no real capture or call controls. The owner performs the actual audio/call tests:

| Test | Expected result |
| --- | --- |
| Native mode: Silence, then Answer | Unsupported action leaves listening available; Answer can act |
| Source-check failure with owner gate on | Retry/manual restart remains possible; no unverified action |
| More than three silence/rejection attempts | Listening continues within the original deadline |
| Remain silent for 15 seconds, then say utha le with a 30-second session | Command remains possible; trace shows the attempts |
| Process death during WhatsApp ring, then a cellular ring | No stale WhatsApp ownership blocks the new cellular episode |
| Answer, utha le, Decline, call kaat do, ten trials each with ringtone, on both explicit engines | Record successes, misses, latency and trace failure reasons; 8/10 is only an initial acceptance target |
| Unrelated/negated speech, paused answer mat karna, conversational not now, TV and ringtone only | No actions; investigate any false activation |
| Other speaker, owner gate off versus on | Off can act on a valid phrase; on measure actual owner rejection/other-speaker acceptance |
| Locked/unlocked; English/Hindi/automatic | Record actual behavior and failure stage |
| Dismiss, screen-off, caller hangs up, permission loss | Capture released and no late action |
| Real Answer/Decline | Confirm the call actually changed, separately from a request log |

“Not now” was removed from defaults. Customized alias lists are preserved and may still intentionally contain it. Only a list exactly matching the old default is migrated.

Keep the speaker threshold/models/native speaker limitation unchanged until measurements justify a separate change.

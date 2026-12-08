# Acasia boundaries

```mermaid
flowchart TD
  E[Verified incoming call or explicit test] --> S[Bounded CallSession]
  S --> C[One AudioRecord input]
  C --> R[Android offline recognition]
  C --> V[Optional local speaker verification]
  R --> G[Exact alias and available-confidence gate]
  V --> G
  G --> L[Persisted episode action latch]
  L --> P{Source}
  P -->|TEST| T[Sandbox outcome only]
  P -->|CELLULAR / WHATSAPP| A[One permitted action route]
  S --> X[Cleanup on end, dismissal, pause, screen-off or deadline]
```

- Home presents readiness; Settings owns configuration; Voice lab owns ephemeral test explanations. Navigation reuses destinations.
- SpeechSourcePolicy checks a synthetic supplied-input marker as a compatibility heuristic; WordEvidencePolicy aligns word quality with command text; VoiceCommandPolicy matches exact aliases and rejects low usable confidence or conflicting commands. Accepted final commands dispatch once without repeat confirmation; the call session owns dispatch.
- VoiceCapture owns the microphone/effects. ProfileSpeechEngine owns its pipe, recognizer, workers and cancellation. SpeakerEncoder owns native streams/models. VoiceProfileStore saves only an atomic model-versioned fingerprint.
- Each recognition attempt has a generation-guarded listener. Rejections/transient failures retry with bounded backoff until the unchanged episode deadline; unsupported actions do not consume the execution latch.
- CallSession owns the incoming episode, deadline, temporary permission/call observers and one controller. Its cleanup releases independent resources even after a release error.
- TestCallProvider cannot dispatch real call actions. TestTrace receives words only for TEST while the lab is active; it does not persist them. Real-call diagnostics store bounded status/action categories and a redacted 20-episode metadata history, with at most 96 events per episode. Voice/button dispatch origins and requested/unverified outcomes are separate.
- Shizuku exposes fixed own-package permission and restricted-panel launch operations. Google Phone remains dialer; secure keyguard is not dismissed.

No action is inferred from rendering a button, recognizing a phrase or merely requesting a legacy Telecom operation. Device tests and remaining limitations are recorded separately.

Stale episode reconciliation preserves known ringing/latch state and unknown cellular state. A fresh verified cellular ring can displace an unowned stale WhatsApp record with no matching provider state. WhatsApp listener reconnect reconciles one complete active snapshot, including the empty case. Debug engine comparison cannot bypass an enabled owner gate.

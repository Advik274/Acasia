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
- SpeechSourcePolicy verifies supplied-input provenance; WordEvidencePolicy aligns word quality with command text; VoiceCommandPolicy matches exact aliases and rejects low usable confidence or conflicting commands. Accepted final commands dispatch once without repeat confirmation; the call session owns dispatch.
- VoiceCapture owns the microphone/effects. ProfileSpeechEngine owns its pipe, recognizer, workers and cancellation. SpeakerEncoder owns native streams/models. VoiceProfileStore saves only an atomic model-versioned fingerprint.
- CallSession owns the incoming episode, deadline, temporary permission/call observers and one controller. Its cleanup releases independent resources even after a release error.
- TestCallProvider cannot dispatch real call actions. TestTrace receives words only for TEST while the lab is active; it does not persist them. Real-call diagnostics store bounded status/action categories only.
- Shizuku exposes fixed own-package permission and restricted-panel launch operations. Google Phone remains dialer; secure keyguard is not dismissed.

No action is inferred from rendering a button, recognizing a phrase or merely requesting a legacy Telecom operation. Device tests and remaining limitations are recorded separately.

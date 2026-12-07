# Voice accuracy and optional enrollment

Status 2026-12-08: v0.4.2 uses Android's installed on-device speech recognizer plus exact phrase/confidence/confirmation policies. It does not implement a dedicated keyword model, speaker verification, voice enrollment or acoustic source separation. Pixel Quick Phrases parity has not been measured.

Keyword recognition estimates **what was said**. Speaker verification estimates **whether a voice matches an enrolled profile**. Combining them is a plausible future design, not a guarantee that only the owner can trigger commands. Enrollment usually creates a voice embedding using a pretrained model, rather than training a large model from scratch.

| Potential benefit | Cost or limitation |
| --- | --- |
| Fewer commands accepted from nearby speakers | Very short words offer little evidence about speaker identity. |
| Optional owner-specific gate, processed locally | Enrollment flow, model size, CPU/latency and profile storage add complexity. |
| Adjustable match threshold | Higher thresholds can reject the owner's voice in noise, illness or at a distance. Lower thresholds admit more other speakers. |
| Profile can be reset/deleted | Similar voices and replayed recordings may still match; it is unsuitable as device authentication. |

Google documents voice-model creation from setup clips and warns about similar voices/recordings in its [Voice Match explanation](https://support.google.com/gemini/answer/14579631?hl=en-IN). [Sherpa-ONNX](https://k2-fsa.github.io/sherpa/onnx/speaker-identification/) provides pretrained speaker-recognition models and Android examples, making it one candidate for an offline prototype. Model weights need their own license/privacy/size review before distribution.

Suggested future design: opt-in local enrollment, app-private profile storage with backups disabled, explicit delete/reset, no raw audio retention by default, then combine call-gated keyword recognition with a calibrated speaker score. Manual call buttons remain available when verification fails. Noise filtering/source separation is a separate problem; matching an identity does not remove background speakers.

Before claiming accuracy, measure command recall and false activations on quiet/noisy/TV/conversation negatives, own and other speakers, different distances, English/Hindi/Hinglish and real ringtone/microphone contention. Record enrollment rejection rates, latency and battery/RAM. No enrollment recordings or such benchmarks have been collected for this release.

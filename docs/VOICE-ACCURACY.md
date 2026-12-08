# Direct commands and local voice matching

v0.4.5, 2026-12-08. Speak **Answer**, **utha le**, **call kaat do** or another exact configured alias. Acasia/assistant is not a required prefix. An optional Acasia wake-prefix setting remains available in Settings.

## What the profile does

The four-step enrollment computes a voice fingerprint using the pretrained 3D-Speaker CAM++ VoxCeleb model. Three samples must be mutually consistent, and a fourth held-out sample must match their normalized mean before saving. This creates a speaker embedding; it does not train a new speech recognizer or teach Android how to spell a phrase.

The private, atomic, no-backup file stores a model identifier and 512 floats only. It is incompatible with another model version/dimension. Delete/disable/re-enroll controls are separate. Leaving setup or receiving a call cancels the current capture. Completed fingerprints remain in an Activity ViewModel across pauses/rotation, in RAM only, and are cleared when setup is closed or the process dies. Voice matching stays off until the user enables it.

Each step has a different short phrase, with a Different phrase option. Capture begins after the Listening indicator, lasts up to eight seconds, and can be finished manually. The live meter distinguishes quiet input and clipping. A reduced energy floor accepts softer processed speech; missing voice detection preserves the full recognition input instead of truncating it to 40 milliseconds. These audio checks do not measure recognition confidence or identify a speaker.

Initial cosine threshold: 0.55. This is an experimental policy threshold, not a probability or a calibrated security/accuracy guarantee. Public upstream samples yielded same-speaker similarities about 0.599 and 0.658 versus 0.142 for one different-speaker pair. That small smoke test is not population validation. Synthetic long-to-short fixtures also matched; the owner's accent/noise performance still needs testing.

## Recognition and identity share one input

On Android 13+, one owned 16-kHz mono AudioRecord captures a bounded utterance. Android's on-device SpeechRecognizer receives that PCM through EXTRA_AUDIO_SOURCE. Speaker verification uses the captured command audio, rather than a second competing microphone. A digitally appended synthetic spoken suffix must be recognized before results are trusted. It contains speech, is never played through the phone speaker, and is removed from displayed commands. This is a compatibility heuristic, not an Android capability handshake or cryptographic source guarantee. A missing marker can also be a recognition/extraction failure.

Whole-input confidence scores include this synthetic check and are not calibrated command confidence. In v0.4.5 a genuine nonzero low aggregate score remains a conservative veto when word evidence is unavailable; it is no longer rewritten to unknown. A high augmented-input score still cannot establish command quality. This can cause additional misses and needs comparison testing. If aligned Android word-level quality is available, medium-high/high word evidence may accept an exact unambiguous alias. When usable confidence is absent, an exact unambiguous final command also acts on the first utterance. No repeat confirmation is requested. Owner matching, when enabled, must pass for that utterance. Low/invalid usable confidence, negation, unrelated/extra words and conflicting actions are rejected. No arbitrary substring or fuzzy command matching.

Without owner matching, the default automatic path may fall back once to the standard on-device recognizer. Debug-only comparison settings can force current supplied audio without fallback or standard recognition. An enabled owner gate ignores the standard option. An enabled owner gate never falls back to unverified speech. No cloud recognition is used.

In the standard path, an all-zero score vector without word evidence is treated as unavailable confidence. An exact unambiguous final command can execute on the first utterance, as requested for v0.4.4. Nonzero low scores, low word evidence, invalid scores and conflicting commands remain rejected. Loudness is not recognition confidence. Removing repeat confirmation can increase accidental activation when the recognizer supplies no quality evidence; direct command recognition does not establish speaker identity.

## Noise and ringtone

The phone's own ringtone can enter its microphone. AcousticEchoCanceler and NoiseSuppressor are requested for the owned recording session when the device provides them. Their availability/effectiveness varies; they do not guarantee ringtone removal, separate a target speaker from a crowd or prevent replay/similar-voice matches.

Enrollment requires useful amplitude and rejects very short, silent or heavily clipped samples. Short command words provide less identity evidence. Ringtone/noise can still cause rejection. Native device tests include generated ringtone-only input and negative speech; they do not measure actual acoustic echo while Google Phone rings.

## Voice lab

The lab shows the current recognized text, matched/rejected command, explanation and actual **simulated** outcome. Rejected input leaves Performed empty; accepted commands dispatch immediately. No real Telecom, Tasker or WhatsApp action is allowed from the TEST provider. Text is limited to the current test view in RAM and clears on leaving; it is not written to diagnostics, files, Git or analytics.

## Sources and next measurements

[Android supplied audio](https://developer.android.com/reference/android/speech/RecognizerIntent#EXTRA_AUDIO_SOURCE), [word recognition parts](https://developer.android.com/reference/android/speech/RecognitionPart), [echo cancellation](https://developer.android.com/reference/android/media/audiofx/AcousticEchoCanceler), [noise suppression](https://developer.android.com/reference/android/media/audiofx/NoiseSuppressor), [Sherpa-ONNX speaker models](https://k2-fsa.github.io/sherpa/onnx/speaker-identification/) and the bundled model/license cards identify the owning APIs/model.

Before claiming broad accuracy, measure real owners and other speakers, quiet/ringtone/TV/conversation conditions, distance, English/Hindi/Hinglish, misses, false activations, replay behavior, latency, RAM and battery. Google itself warns that similar or recorded voices can match [Voice Match](https://support.google.com/gemini/answer/14579631?hl=en-IN). This release does not claim biometric authentication or Pixel-level accuracy.

## Listening recovery and diagnostics

Unsupported actions, rejected speech and transient errors retry with 0.5–2-second delay until the original 5–30-second deadline. No repeat confirmation is required. Permission/model failures allow manual retry after correction; missing permission does not start capture. Restarting an attempt invalidates its listener token so late callbacks cannot act in a new attempt. Listening still has capture/processing gaps in the current shared-input implementation.

A bounded app-private history retains 20 episodes and 96 metadata events per episode: timings, engine/language, capture duration/energy, extraction failure category, confidence/word evidence, speaker quality/similarity, policy decision, and action origin/request outcome. No transcripts/audio/caller names/numbers/tokens are accepted by the trace fields. See VOICE-RELIABILITY.md. More retries increase exposure to accidental activations; this release does not establish noise accuracy.

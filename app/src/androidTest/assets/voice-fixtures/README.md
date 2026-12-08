# Synthetic test audio

These PCM WAV files were generated locally with a Windows system speech voice, except ringtone.wav, which is a generated modulated pair of sine tones. They contain no human enrollment, private calls or microphone recordings. Tests inject these files into Android's on-device recognizer; they are not played aloud.

They are integration fixtures, not an accent/noise benchmark. No claim about the owner's voice, real ringtone acoustics or real call outcomes follows from recognizing them. The main APK's voice-markers assets are separate synthetic source-verification suffixes; they are sent only into recognition and stripped from the resulting command.

# Third-party notices

Acasia's original source is licensed under MIT; see LICENSE. AndroidX libraries and Material Components for Android retain their Apache License 2.0 terms and respective copyright notices. A copy is in licenses/Apache-2.0.txt and the APK's open_source_licenses.txt asset.

The Android SDK/toolchain and Gradle wrapper retain their upstream licenses. Gradle wrapper source headers are preserved. Android word recognition uses separately installed system speech services. The optional speaker path bundles the dependencies below.

Sherpa-ONNX 2.0.3 and Kotlin stdlib 2.2.21 retain Apache-2.0 terms. The 3D-Speaker CAM++ VoxCeleb speaker model is Apache-2.0 per its publisher's v1.0.2 ModelScope card. ONNX Runtime 1.28.2 is MIT licensed; its full ThirdPartyNotices are included. kaldi-native-fbank 1.23.1 and kissfft retain their upstream notices. Full texts and the speaker-model card are in app/src/main/assets/voice-licenses/ and packaged in the APK. voice-dependencies.gradle pins download locations and SHA-256 checksums; no model/native binaries are stored in Git.

Shizuku API and provider 13.1.5 are MIT licensed, copyright 2021 RikkaW. The full notice is included in [licenses/Shizuku-API-MIT.txt](licenses/Shizuku-API-MIT.txt) and the APK asset. See [upstream Shizuku-API](https://github.com/RikkaApps/Shizuku-API). No Shizuku server is bundled.

Two AOSP files were downloaded locally for research. They are excluded from Git and from the APK; their original Apache notices remain in the local files. The published research notes link to their upstream sources instead of vendoring them.

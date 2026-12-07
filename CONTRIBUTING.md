# Contributing to Acasia

Acasia is an experimental offline Android assistant. Open an issue with the Android version, device, Acasia version, selected mode and redacted diagnostics. Do not post pairing tokens, phone numbers, caller identities, raw notifications, recordings, signing keys or account credentials.

## Development

Fork the repository or use a focused branch such as `codex/short-description`. Preserve package identity, existing preferences and the authenticated Tasker bridge. Explain behavior changes in the changelog.

Run the commands in README.md before opening a pull request. GitHub Actions checks debug compilation, lint, JUnit tests and the preserved policy harnesses. APKs built in CI have ephemeral debug signing keys and may not upgrade an existing installation signed elsewhere.

Tests must cover meaningful behavior changes. Device tests must distinguish real incoming calls from policy simulations. Never present compilation or mocked callbacks as proof of Android 17 functionality.

## Project requirements

- No cloud fallback, stored audio, always-listening microphone, hidden APIs, privileged-permission workarounds or recurring call-state polling.
- Capture only during verified incoming sessions or an explicitly initiated, clearly labeled sandbox microphone test; release all resources on interruption. Sandbox actions must never reach real call controllers.
- Keep Google Phone as the default dialer and fail closed for ambiguous calls or commands.
- Preserve one episode and one action across native and Tasker routes.
- Document unsupported Android/WhatsApp contracts and preserve third-party license notices.

## Versions and releases

Use semantic version tags. The `v0.3.0` tag imports the preserved v0.3 source snapshot; it is not fabricated earlier development history. `v0.4.0` is the Independence development release. Tags identify committed source; unverified functionality must be marked experimental in release notes.

Do not commit APKs, generated builds, local.properties, machine paths or signing keys. Attach distributable artifacts to a GitHub release. Keep the existing debug keystore private if maintaining local upgrade compatibility. Production signing needs a separately configured private key and is not set up by this repository.

Contributions to Acasia are provided under the MIT license. Third-party components retain their original licenses.

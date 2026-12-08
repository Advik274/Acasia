# Test without borrowing a phone

The easiest route is **Voice lab** on the installed app. It uses a labeled TEST provider and displays Heard / Command / Performed. A performed action is simulated; it never reaches real call controls. Display/lock tests are under the expandable panel.

## Windows Android emulator

Install Android Emulator and the API 37 Google Play 16 KB x86_64 system image in Android Studio SDK Manager. The helper uses a dedicated Acasia_Test_API37 AVD and 4 GB RAM; it does not wipe existing AVDs.

```powershell
.\tools\start-test-emulator.ps1 -Visible
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb -s emulator-5556 install -r app\build\outputs\apk\debug\app-debug.apk
```

Omit `-Visible` for headless operation. The helper's skip-adb-auth option applies only to this developer emulator, not a real phone. Close an existing instance with `adb -s emulator-5556 emu kill` before launching another one on the same port.

```powershell
.\tools\simulate-call.ps1 ring
.\tools\simulate-call.ps1 status
.\tools\simulate-call.ps1 answer
.\tools\simulate-call.ps1 end
```

The script validates both the emulator serial and ro.kernel.qemu before sending console commands. These are virtual cellular calls, not network calls. Platform Phone behavior depends on the system image/SIM configuration. On-device recognizer models may be absent in an emulator; use the Pixel for hardware/offline-model accuracy checks.

## Native integration tests

Build the debug Android test APK, install it alongside its matching debug app, then run:

```text
adb -s DEVICE_SERIAL shell am instrument -w -r com.acasia.calls.test/androidx.test.runner.AndroidJUnitRunner
```

Tests inject synthetic speech and use an isolated profile directory/preferences. They do not enroll the real owner. The suite includes native embedding/storage, supplied-input recognition, direct commands, negative/ringtone input, owner matching and the lab's simulated action trace. Installed offline languages and a compatible recognizer are needed for recognition cases. See DEVICE-TESTING.md for the checks actually executed.

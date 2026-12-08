param(
    [ValidateSet('ring','answer','end','status')][string]$Action = 'ring',
    [string]$Serial = 'emulator-5556',
    [ValidatePattern('^[0-9]{3,12}$')][string]$Number = '5550100',
    [string]$SdkPath = "$env:LOCALAPPDATA\Android\Sdk"
)
$ErrorActionPreference = 'Stop'
if ($Serial -notmatch '^emulator-[0-9]+$') { throw 'This script accepts Android emulators only.' }
$adb = Join-Path $SdkPath 'platform-tools\adb.exe'
$isVirtual = (& $adb -s $Serial shell getprop ro.kernel.qemu).Trim()
if ($isVirtual -ne '1') { throw 'Target is not a verified emulator; no call command was sent.' }
switch ($Action) {
    'ring' { & $adb -s $Serial emu gsm call $Number }
    'answer' { & $adb -s $Serial emu gsm accept $Number }
    'end' { & $adb -s $Serial emu gsm cancel $Number }
    'status' { & $adb -s $Serial emu gsm list }
}
if ($LASTEXITCODE -ne 0) { throw "Emulator call command failed ($LASTEXITCODE)." }

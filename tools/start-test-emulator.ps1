param(
    [string]$SdkPath = "$env:LOCALAPPDATA\Android\Sdk",
    [switch]$Visible
)
$ErrorActionPreference = 'Stop'
$testAvdName = 'Acasia_Test_API37'
$testAvdRoot = Join-Path $env:USERPROFILE '.android\avd'
$testAvdDir = Join-Path $testAvdRoot "$testAvdName.avd"
$image = 'system-images\android-37.0\google_apis_playstore_ps16k\x86_64\'
$emulator = Join-Path $SdkPath 'emulator\emulator.exe'
if (-not (Test-Path -LiteralPath $emulator)) { throw 'Install Android Emulator using Android Studio SDK Manager first.' }
if (-not (Test-Path -LiteralPath (Join-Path $SdkPath "$image\system.img"))) { throw 'Install the API 37 Google Play 16 KB x86_64 system image using SDK Manager first.' }
if (-not (Test-Path -LiteralPath $testAvdDir)) {
    New-Item -ItemType Directory -Path $testAvdDir -Force | Out-Null
    @"
AvdId=$testAvdName
avd.ini.displayname=Acasia Test API 37
avd.ini.encoding=UTF-8
abi.type=x86_64
hw.cpu.arch=x86_64
hw.cpu.ncore=2
hw.ramSize=4096
hw.lcd.width=1080
hw.lcd.height=2400
hw.lcd.density=420
hw.gpu.enabled=yes
hw.gpu.mode=auto
hw.keyboard=yes
hw.audioInput=yes
hw.audioOutput=yes
disk.dataPartition.size=6G
image.sysdir.1=$image
tag.id=google_apis_playstore
target=android-37.0
"@ | Set-Content -LiteralPath (Join-Path $testAvdDir 'config.ini') -Encoding utf8
    "avd.ini.encoding=UTF-8`npath=$testAvdDir`npath.rel=avd\$testAvdName.avd`ntarget=android-37.0" | Set-Content -LiteralPath (Join-Path $testAvdRoot "$testAvdName.ini") -Encoding utf8
}
$previousAvdHome = $env:ANDROID_AVD_HOME
try {
    $env:ANDROID_AVD_HOME = $testAvdRoot
    $launchArgs = @('-avd',$testAvdName,'-port','5556','-memory','4096','-no-snapshot','-no-boot-anim','-skip-adb-auth','-gpu','swiftshader_indirect')
    if (-not $Visible) { $launchArgs += @('-no-window','-no-audio') }
    $options = @{ FilePath=$emulator; ArgumentList=$launchArgs; PassThru=$true }
    if (-not $Visible) { $options.WindowStyle='Hidden' }
    $process = Start-Process @options
    Write-Output "Started isolated Acasia emulator (PID $($process.Id)), serial emulator-5556. Existing AVD data was not wiped."
} finally {
    $env:ANDROID_AVD_HOME = $previousAvdHome
}

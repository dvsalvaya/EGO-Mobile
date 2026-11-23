$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$avd = 'Medium_Phone_API_37.0'
$port = 5560
$serial = "emulator-$port"
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'

$devices = & $adb devices
if ($LASTEXITCODE -ne 0) { throw 'Falha ao listar os dispositivos Android.' }
$visible = $false
foreach ($line in $devices) {
    if ($line -notmatch '^(emulator-\d+)\s+device\b') { continue }
    $id = $Matches[1]
    if ((& $adb -s $id emu avd name) -notcontains $avd) { continue }
    $headless = Get-CimInstance Win32_Process -Filter "Name='qemu-system-x86_64-headless.exe'" | Where-Object { $_.CommandLine -match ('-avd\s+"?' + [regex]::Escape($avd) + '"?(\s|$)') }
    if ($headless) {
        & $adb -s $id emu kill
        if ($LASTEXITCODE -ne 0) { throw "Falha ao fechar $id." }
        foreach ($process in $headless) { Wait-Process -Id $process.ProcessId -Timeout 45 -ErrorAction SilentlyContinue }
    } else {
        $serial = $id
        $visible = $true
        break
    }
}
if (-not $visible) {
    if ((& $adb devices) -match "^$serial\s") { throw "Porta $port ocupada." }
    $emulator = Start-Process -FilePath "$sdk\emulator\emulator.exe" -ArgumentList '-avd',$avd,'-port',"$port",'-no-snapshot-load' -PassThru
}

Write-Host "Aguardando o Android em $serial..."
$deadline = (Get-Date).AddMinutes(5)
do {
    Start-Sleep -Seconds 2
    if ($emulator -and $emulator.HasExited -and $emulator.ExitCode -ne 0) { throw "O emulador encerrou com codigo $($emulator.ExitCode)." }
    $devices = & $adb devices
    if ($devices -match "^$serial\s+device\b") {
        $boot = & $adb -s $serial shell getprop sys.boot_completed
        if ($boot -eq '1') { break }
    }
    if ((Get-Date) -ge $deadline) { throw "Tempo esgotado ao iniciar $serial." }
} while ($true)

& .\gradlew.bat :app:assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'Falha ao compilar o aplicativo.' }
& $adb -s $serial install -r '.\app\build\outputs\apk\debug\app-debug.apk'
if ($LASTEXITCODE -ne 0) { throw 'Falha ao instalar o APK.' }
& $adb -s $serial shell am start -W -n 'com.ego.mobile/.MainActivity'
if ($LASTEXITCODE -ne 0) { throw 'Falha ao abrir o aplicativo.' }

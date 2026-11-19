# Przekierowuje porty emulatora na hosta: 8080 (backend) i 8081 (Keycloak)

$sdkRoots = @($env:ANDROID_HOME, (Join-Path $env:LOCALAPPDATA 'Android\Sdk')) | Where-Object { $_ }
$adb = $sdkRoots |
    ForEach-Object { Join-Path $_ 'platform-tools\adb.exe' } |
    Where-Object { Test-Path $_ } |
    Select-Object -First 1

if (-not $adb) {
    Write-Error "Nie znaleziono adb.exe. Sprawdzono: $($sdkRoots -join ', ') (podkatalog platform-tools). Ustaw ANDROID_HOME lub zainstaluj Android SDK Platform-Tools."
    exit 1
}

& $adb wait-for-device

foreach ($port in 8080, 8081) {
    & $adb reverse "tcp:$port" "tcp:$port"
    if ($LASTEXITCODE -ne 0) {
        Write-Error "adb reverse tcp:$port nie powiodło się. Czy emulator jest uruchomiony (adb devices)?"
        exit $LASTEXITCODE
    }
}

& $adb reverse --list

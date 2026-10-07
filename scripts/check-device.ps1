$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$sdkPath = $env:ANDROID_HOME
if (-not $sdkPath) { $sdkPath = $env:ANDROID_SDK_ROOT }
$localProperties = Join-Path $projectRoot 'local.properties'
if (Test-Path -LiteralPath $localProperties) {
    $sdkLine = Get-Content -LiteralPath $localProperties |
        Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
    if ($sdkLine) {
        $sdkPath = $sdkLine.Substring(8).Replace('\:', ':').Replace('\\', '\')
    }
}
if (-not $sdkPath) { $sdkPath = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adbPath = Join-Path $sdkPath 'platform-tools\adb.exe'
if (-not (Test-Path -LiteralPath $adbPath)) {
    throw "No se encontro ADB en $adbPath. Instala Android SDK Platform-Tools desde SDK Manager."
}
& $adbPath devices -l
if ($LASTEXITCODE -ne 0) { throw 'ADB no pudo consultar los dispositivos.' }
Write-Host ''
Write-Host 'device: conectado y autorizado para ejecutar la aplicacion.'
Write-Host 'unauthorized: desbloquea el telefono y acepta la autorizacion USB.'
Write-Host 'offline: reconecta el cable y comprueba la depuracion USB.'
Write-Host 'Lista vacia: comprueba depuracion USB, cable de datos y controlador USB del fabricante.'

# Menjalankan Gradle wrapper proyek Android dengan JDK bawaan Android Studio.
# Pemakaian (dari root repo):  .\scripts\gw.ps1 check
# Tidak mengubah konfigurasi global apa pun; semua variabel hanya berlaku di proses ini.
$ErrorActionPreference = 'Stop'

$jbr = 'C:\Program Files\Android\Android Studio\jbr'
if ($env:SIGAP_JAVA_HOME) { $env:JAVA_HOME = $env:SIGAP_JAVA_HOME } else { $env:JAVA_HOME = $jbr }

# Di mesin ini JDK gagal membuat socket AF_UNIX di folder %TEMP% ("Unable to establish loopback connection"
# dari Selector NIO — dipakai klien/daemon Gradle dan worker uji). Arahkan socket ke ~/.gradle/udtmp untuk
# semua JVM turunan proses ini. Path pendek 8.3 dipakai supaya tidak ada spasi di JAVA_TOOL_OPTIONS.
$ud = Join-Path $env:USERPROFILE '.gradle\udtmp'
New-Item -ItemType Directory -Force $ud | Out-Null
$fso = New-Object -ComObject Scripting.FileSystemObject
$udShort = $fso.GetFolder($ud).ShortPath
# Robolectric mengunduh android-all ke repo Maven lokal lalu membacanya lewat URL; spasi di path pengguna (mis. "C:\Users\Nama Kamu")
# menjadi %20 dan file tidak ditemukan ("Unable to load Robolectric native runtime library"). Pakai path 8.3.
$m2 = Join-Path $env:USERPROFILE '.m2\repository'
New-Item -ItemType Directory -Force $m2 | Out-Null
$m2Short = $fso.GetFolder($m2).ShortPath
$env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=$udShort -Dmaven.repo.local=$m2Short"

$androidDir = Join-Path (Split-Path -Parent $PSScriptRoot) 'android'
Push-Location $androidDir
try {
  # Native stderr (mis. "Picked up JAVA_TOOL_OPTIONS") tidak boleh dianggap error oleh PowerShell 5.1.
  $ErrorActionPreference = 'Continue'
  & .\gradlew.bat @args 2>&1 | ForEach-Object {
    $line = "$_"
    if ($line -notmatch '^Picked up JAVA_TOOL_OPTIONS' -and $line -ne 'System.Management.Automation.RemoteException') { $line }
  }
  $code = $LASTEXITCODE
} finally {
  Pop-Location
}
exit $code

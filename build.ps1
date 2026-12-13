# Builds Q50 Gauges and Q50 Probe for the Infiniti InTouch head unit (Android 2.3, API 10, x86):
# tests -> icons -> javac against android-10 -> d8 -> aapt -> zipalign -> apksigner -> .epk
#
#   .\build.ps1                 # tests + both apps -> dist\
#   .\build.ps1 -Previews       # also renders screen previews to build\preview
#
# Needs: JDK 17+ and an Android SDK with build-tools;34.0.0 and platforms;android-10.
# Set $env:JAVA_HOME / $env:ANDROID_HOME, or the defaults below are used.
param([switch]$Previews, [switch]$SkipTests)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

# ---- toolchain ----------------------------------------------------------------
$jdk = $env:JAVA_HOME
if (-not $jdk) { $jdk = (Get-ChildItem 'C:\Program Files\Microsoft', 'C:\Program Files\Eclipse Adoptium', 'C:\Program Files\Java' -Directory -ErrorAction SilentlyContinue | Where-Object Name -match '^jdk-(1[7-9]|2\d)' | Select-Object -First 1).FullName }
if (-not $jdk -or -not (Test-Path "$jdk\bin\javac.exe")) { throw 'JDK 17+ not found. Install it or set JAVA_HOME.' }
$env:JAVA_HOME = $jdk
$env:PATH = "$jdk\bin;$env:PATH"
$sdk = $env:ANDROID_HOME
if (-not $sdk) { $sdk = Join-Path $env:USERPROFILE 'Android\Sdk' }
$bt = Join-Path $sdk 'build-tools\34.0.0'
$androidJar = Join-Path $sdk 'platforms\android-10\android.jar'
foreach ($p in @("$bt\aapt.exe", "$bt\d8.bat", "$bt\zipalign.exe", "$bt\apksigner.bat", $androidJar)) {
    if (-not (Test-Path $p)) { throw "Missing $p. Install build-tools;34.0.0 and platforms;android-10." }
}
$javac = "$jdk\bin\javac.exe"; $java = "$jdk\bin\java.exe"; $jar = "$jdk\bin\jar.exe"; $keytool = "$jdk\bin\keytool.exe"

function Invoke-Tool([string]$exe, [string[]]$toolArgs) {
    & $exe @toolArgs
    if ($LASTEXITCODE -ne 0) { throw "$([IO.Path]::GetFileName($exe)) failed ($LASTEXITCODE)" }
}

$versionName = ([regex]::Match((Get-Content app\src\com\q50intouch\gauges\core\Version.java -Raw), 'NAME = "([^"]+)"')).Groups[1].Value
$versionCode = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()   # always higher, so App Garage offers it as an update
Write-Host "Q50 Gauges $versionName (versionCode $versionCode)"

$core = @(Get-ChildItem -Recurse app\src\com\q50intouch\gauges\core, app\src\com\q50intouch\gauges\screens -Filter *.java | ForEach-Object FullName)

# ---- desktop: tests, EPK self-test, icons, previews --------------------------
$desk = 'build\desktop'
if (Test-Path $desk) { Remove-Item -Recurse -Force $desk }
New-Item -ItemType Directory -Force $desk | Out-Null
$deskSrc = $core + @(Get-ChildItem tools\preview, tools\test -Filter *.java | ForEach-Object FullName)
Invoke-Tool $javac (@('-encoding', 'UTF-8', '-nowarn', '-d', $desk) + $deskSrc)
if (-not $SkipTests) {
    Write-Host '== tests'
    Invoke-Tool $java @('-cp', $desk, 'Tests', 'app\assets\fonts')
    Invoke-Tool $java @('tools\EpkTool.java', 'selftest')
}
Write-Host '== icons'
Invoke-Tool $java @('-cp', $desk, 'MakeIcon', 'app\assets\fonts', 'app\res\drawable-nodpi\ic_launcher.png', 'probe\res\drawable-nodpi\ic_launcher.png')
if ($Previews) {
    Write-Host '== previews'
    Invoke-Tool $java @('-cp', $desk, 'Preview', 'app\assets\fonts', 'build\preview')
}

# ---- signing key (kept outside the repo so updates keep the same signature) ---
$keyDir = Join-Path $env:USERPROFILE '.q50gauges'
$ks = Join-Path $keyDir 'release.jks'
$passFile = Join-Path $keyDir 'keystore-password.txt'
if (-not (Test-Path $ks)) {
    New-Item -ItemType Directory -Force $keyDir | Out-Null
    $bytes = New-Object byte[] 18
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $pw = [Convert]::ToBase64String($bytes) -replace '[+/=]', 'x'
    [IO.File]::WriteAllText($passFile, $pw)
    Invoke-Tool $keytool @('-genkeypair', '-noprompt', '-keystore', $ks, '-alias', 'q50gauges', '-keyalg', 'RSA', '-keysize', '2048',
        '-validity', '10000', '-storepass', $pw, '-keypass', $pw, '-dname', 'CN=Q50 InTouch Gauges')
    Write-Host "Created signing key $ks (password in $passFile). Back up both: updates must be signed with it."
}
$pw = (Get-Content $passFile -Raw).Trim()

# ---- android builds ------------------------------------------------------------
New-Item -ItemType Directory -Force dist | Out-Null

function Build-Apk([string]$name, [string]$dir, [string[]]$sources) {
    Write-Host "== $name"
    $b = "build\$name"
    if (Test-Path $b) { Remove-Item -Recurse -Force $b }
    New-Item -ItemType Directory -Force "$b\classes", "$b\dex" | Out-Null
    # compile against the Android 2.3 library itself, so nothing newer than API 10 can slip in
    Invoke-Tool $javac (@('-encoding', 'UTF-8', '-source', '8', '-target', '8', '-bootclasspath', $androidJar, '-Xlint:-options', '-nowarn', '-d', "$b\classes") + $sources)
    Invoke-Tool $jar @('cf', "$b\classes.jar", '-C', "$b\classes", '.')
    Invoke-Tool "$bt\d8.bat" @('--release', '--min-api', '10', '--lib', $androidJar, '--output', "$b\dex", "$b\classes.jar")
    $m = (Get-Content "$dir\AndroidManifest.xml" -Raw) -replace 'android:versionCode="[0-9]+"', "android:versionCode=`"$versionCode`"" -replace 'android:versionName="[^"]*"', "android:versionName=`"$versionName`""
    [IO.File]::WriteAllText((Join-Path $root "$b\AndroidManifest.xml"), $m, (New-Object Text.UTF8Encoding($false)))
    Invoke-Tool "$bt\aapt.exe" @('package', '-f', '-M', "$b\AndroidManifest.xml", '-S', "$dir\res", '-A', 'app\assets', '-I', $androidJar, '-F', "$b\unsigned.apk")
    Push-Location "$b\dex"
    try { Invoke-Tool "$bt\aapt.exe" @('add', '..\unsigned.apk', 'classes.dex') | Out-Null } finally { Pop-Location }
    Invoke-Tool "$bt\zipalign.exe" @('-f', '-p', '4', "$b\unsigned.apk", "$b\aligned.apk")
    Invoke-Tool "$bt\apksigner.bat" @('sign', '--ks', $ks, '--ks-key-alias', 'q50gauges', '--ks-pass', "pass:$pw", '--key-pass', "pass:$pw",
        '--min-sdk-version', '10', '--v1-signing-enabled', 'true', '--v2-signing-enabled', 'true', '--v4-signing-enabled', 'false', '--out', "dist\$name.apk", "$b\aligned.apk")
    Invoke-Tool "$bt\apksigner.bat" @('verify', '--min-sdk-version', '10', "dist\$name.apk")
    Invoke-Tool $java @('tools\EpkTool.java', 'build', 'keys\obu_cert.pem', "dist\$name.epk", "dist\$name.apk")
}

$android = @(Get-ChildItem -Recurse app\src\com\q50intouch\gauges\android -Filter *.java | ForEach-Object FullName)
Build-Apk 'q50gauges' 'app' ($core + $android)
$probe = @(Get-ChildItem -Recurse probe\src -Filter *.java | ForEach-Object FullName)
Build-Apk 'q50probe' 'probe' ($core + @("$root\app\src\com\q50intouch\gauges\android\AndroidGfx.java") + $probe)

Write-Host '== verify'
foreach ($n in 'q50gauges', 'q50probe') {
    & "$bt\aapt.exe" dump badging "dist\$n.apk" | Select-String -Pattern '^(package|sdkVersion|uses-permission|launchable-activity|native-code)'
}
$sums = Get-ChildItem dist -Include *.apk, *.epk -Recurse | ForEach-Object { "{0}  {1}" -f (Get-FileHash $_.FullName -Algorithm SHA256).Hash.ToLower(), $_.Name }
[IO.File]::WriteAllLines((Join-Path $root 'dist\SHA256SUMS.txt'), $sums)
Get-ChildItem dist | Select-Object Name, Length | Format-Table -AutoSize
Write-Host 'Done. Copy dist\q50gauges.epk (and dist\q50probe.epk) to the root of a FAT32 USB stick.'

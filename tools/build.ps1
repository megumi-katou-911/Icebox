# ============================================================
#  Icebox - offline APK build script
#  aapt2 -> javac -> d8 -> zipalign -> apksigner (no Gradle)
#
#  Requirements:
#    - Windows PowerShell 5.1+ (or PowerShell 7)
#    - JDK 8+ on PATH, or JAVA_HOME set
#    - Android SDK Platform 34 + Build Tools (35.0.0 recommended)
#    - ANDROID_HOME or ANDROID_SDK_ROOT set
#
#  Run from the repository root:
#    .\tools\build.ps1
#
#  Release signing (recommended):
#    $env:ICEBOX_KEYSTORE      = "C:\secure\icebox-release.jks"
#    $env:ICEBOX_KEYSTORE_PASS = "..."
#    $env:ICEBOX_KEY_ALIAS     = "icebox"
#  Without these, a local development key is created in keys/.
#  Never commit keys/ or *.jks / *.keystore to GitHub.
# ============================================================
$ErrorActionPreference = 'Stop'

$SDK = $env:ANDROID_HOME
if (-not $SDK) { $SDK = $env:ANDROID_SDK_ROOT }
if (-not $SDK -or -not (Test-Path $SDK)) {
    throw "Set ANDROID_HOME (or ANDROID_SDK_ROOT) to your Android SDK directory."
}

$BT = Join-Path $SDK "build-tools\35.0.0"
if (-not (Test-Path $BT)) {
    $latestBt = Get-ChildItem (Join-Path $SDK "build-tools") -Directory -ErrorAction SilentlyContinue |
        Sort-Object { [version]$_.Name } -Descending | Select-Object -First 1
    if (-not $latestBt) { throw "No Android build-tools found under $SDK." }
    $BT = $latestBt.FullName
}

$AJ = Join-Path $SDK "platforms\android-34\android.jar"
if (-not (Test-Path $AJ)) {
    $latestPlatform = Get-ChildItem (Join-Path $SDK "platforms") -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending | Select-Object -First 1
    if (-not $latestPlatform) { throw "No Android platform found under $SDK." }
    $AJ = Join-Path $latestPlatform.FullName "android.jar"
}

$JAVAC = $null
if ($env:JAVA_HOME) {
    $candidate = Join-Path $env:JAVA_HOME "bin\javac.exe"
    if (Test-Path $candidate) { $JAVAC = $candidate }
}
if (-not $JAVAC) {
    $cmd = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($cmd) { $JAVAC = $cmd.Source }
}
if (-not $JAVAC) { throw "javac not found. Install a JDK and set JAVA_HOME." }
$KEYTOOL = Join-Path (Split-Path (Split-Path $JAVAC)) "bin\keytool.exe"
if (-not (Test-Path $KEYTOOL)) { $KEYTOOL = "keytool.exe" }

$KS = $env:ICEBOX_KEYSTORE
if (-not $KS) { $KS = "keys\icebox-local.keystore" }
$KS_PASS = $env:ICEBOX_KEYSTORE_PASS
if (-not $KS_PASS) { $KS_PASS = "icebox-local" }
$KS_ALIAS = $env:ICEBOX_KEY_ALIAS
if (-not $KS_ALIAS) { $KS_ALIAS = "icebox" }

# Keep the web app and the APK asset in sync.
New-Item -ItemType Directory "android\assets\www" -Force | Out-Null
Copy-Item "Icebox.html" "android\assets\www\index.html" -Force
Copy-Item "xlsx.full.min.js" "android\assets\www\xlsx.full.min.js" -Force
Copy-Item "Icebox.html" "dist\ICEBOX_v2.0.html" -Force

Write-Host "==> clean build dir" -ForegroundColor Cyan
if (Test-Path "build") { Remove-Item "build" -Recurse -Force }
New-Item -ItemType Directory "build\classes" -Force | Out-Null
New-Item -ItemType Directory "build\dex" -Force | Out-Null
if (-not (Test-Path "dist")) { New-Item -ItemType Directory "dist" | Out-Null }

function Invoke-Step($name, $exe, $arguments) {
    Write-Host "==> $name" -ForegroundColor Cyan
    & $exe @arguments
    if ($LASTEXITCODE -ne 0) { throw "$name FAILED (exit $LASTEXITCODE)" }
}

# ---------- 1. compile resources ----------
Invoke-Step "aapt2 compile" "$BT\aapt2.exe" @(
    "compile", "--dir", "android\res", "-o", "build\res.zip"
)

# ---------- 2. link resources + manifest ----------
Invoke-Step "aapt2 link" "$BT\aapt2.exe" @(
    "link",
    "-o", "build\base.apk",
    "-I", $AJ,
    "--manifest", "android\AndroidManifest.xml",
    "--min-sdk-version", "24",
    "--target-sdk-version", "34",
    "--auto-add-overlay",
    "build\res.zip"
)

# ---------- 3. compile java ----------
Write-Host "==> javac" -ForegroundColor Cyan
$prevEap = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
$jout = & $JAVAC -encoding UTF-8 -source 8 -target 8 -nowarn -Xlint:-options `
         -bootclasspath $AJ -d "build\classes" `
         "android\src\com\feng\icebox\MainActivity.java" `
         "android\src\com\feng\icebox\CameraFileProvider.java" 2>&1
$jexit = $LASTEXITCODE
$ErrorActionPreference = $prevEap
if ($jexit -ne 0) {
    $jout | ForEach-Object { Write-Host $_ }
    throw "javac FAILED"
}

# ---------- 4. dex ----------
Write-Host "==> d8" -ForegroundColor Cyan
$classFiles = @()
Get-ChildItem "build\classes" -Recurse -Filter *.class | ForEach-Object {
    $classFiles += $_.FullName.Substring($PWD.Path.Length + 1)
}
if ($classFiles.Count -eq 0) { throw "no .class files produced" }
& "$BT\d8.bat" --release --min-api 24 --lib $AJ --output "build\dex" @classFiles
if ($LASTEXITCODE -ne 0) { throw "d8 FAILED" }
if (-not (Test-Path "build\dex\classes.dex")) { throw "classes.dex not produced" }

# ---------- 5. add classes.dex + web assets ----------
Write-Host "==> add classes.dex and assets" -ForegroundColor Cyan
Copy-Item "build\base.apk" "build\unsigned.apk" -Force
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open((Join-Path $PWD "build\unsigned.apk"), 'Update')
try {
    if (-not $zip.GetEntry("classes.dex")) {
        [void][System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $zip, (Join-Path $PWD "build\dex\classes.dex"), "classes.dex",
            [System.IO.Compression.CompressionLevel]::Optimal)
    }
    $assetMap = @{
        "assets/www/index.html" = "android\assets\www\index.html"
        "assets/www/xlsx.full.min.js" = "android\assets\www\xlsx.full.min.js"
    }
    foreach ($entry in $assetMap.Keys) {
        if (-not $zip.GetEntry($entry)) {
            [void][System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $zip, (Join-Path $PWD $assetMap[$entry]), $entry,
                [System.IO.Compression.CompressionLevel]::Optimal)
        }
    }
} finally { $zip.Dispose() }

# ---------- 6. align ----------
Invoke-Step "zipalign" "$BT\zipalign.exe" @(
    "-p", "-f", "4", "build\unsigned.apk", "build\aligned.apk"
)

# ---------- 7. sign (local dev key on first run) ----------
if (-not (Test-Path $KS)) {
    $keyDir = Split-Path $KS
    if ($keyDir -and -not (Test-Path $keyDir)) { New-Item -ItemType Directory $keyDir -Force | Out-Null }
    Write-Host "==> generate local development signing key" -ForegroundColor Cyan
    Write-Warning "Using a local development key. Set ICEBOX_KEYSTORE / ICEBOX_KEYSTORE_PASS for a release build."
    & $KEYTOOL -genkeypair -v `
        -keystore $KS -alias $KS_ALIAS -keyalg RSA -keysize 2048 -validity 10950 `
        -storepass $KS_PASS -keypass $KS_PASS `
        -dname "CN=Icebox Local, OU=Development, O=Icebox, C=CN"
    if ($LASTEXITCODE -ne 0) { throw "keytool FAILED" }
}

$OUT_APK = "dist\ICEBOX_v2.0.apk"
Invoke-Step "apksigner" "$BT\apksigner.bat" @(
    "sign",
    "--ks", $KS,
    "--ks-key-alias", $KS_ALIAS,
    "--ks-pass", "pass:$KS_PASS",
    "--key-pass", "pass:$KS_PASS",
    "--v1-signing-enabled", "true",
    "--v2-signing-enabled", "true",
    "--min-sdk-version", "24",
    "--out", $OUT_APK,
    "build\aligned.apk"
)

# ---------- 8. verify ----------
Write-Host "==> apksigner verify" -ForegroundColor Cyan
& "$BT\apksigner.bat" verify --verbose --print-certs $OUT_APK
if ($LASTEXITCODE -ne 0) { throw "signature verification FAILED" }

$size = [math]::Round((Get-Item $OUT_APK).Length / 1KB, 1)
Write-Host ""
Write-Host "BUILD OK -> $OUT_APK ($size KB)" -ForegroundColor Green
Write-Host "Web app: Icebox.html  |  APK asset: android\assets\www\index.html"

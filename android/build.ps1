param(
    [string]$OutDir = ""
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
$app = Join-Path $root "app"
$tools = Join-Path $root "tools"
$bt = Join-Path $tools "bt\android-14"
$androidJar = Join-Path $tools "platform\android-34\android.jar"
$build = Join-Path $root "build"
$keystore = Join-Path $root "keystore\qbang-release.jks"
$apkName = "QbangQuery-v1.0.0.apk"

if ([string]::IsNullOrWhiteSpace($OutDir)) {
    $OutDir = Join-Path (Split-Path $root -Parent) "release"
}
if (-not [System.IO.Path]::IsPathRooted($OutDir)) {
    $OutDir = Join-Path $root $OutDir
}

# Download the official Android build-tools 34 and platform 34 on first build.
if (-not (Test-Path "$bt\aapt2.exe") -or -not (Test-Path $androidJar)) {
    Write-Host "[0/8] download build-tools 34 and platform 34 (first run only, ~115 MB)"
    $dl = Join-Path $tools "_download"
    New-Item -ItemType Directory -Force -Path $dl, (Join-Path $tools "bt"), (Join-Path $tools "platform") | Out-Null
    $ProgressPreference = "SilentlyContinue"
    Invoke-WebRequest -Uri "https://dl.google.com/android/repository/build-tools_r34-windows.zip" -OutFile "$dl\bt.zip"
    Expand-Archive -Path "$dl\bt.zip" -DestinationPath (Join-Path $tools "bt") -Force
    Invoke-WebRequest -Uri "https://dl.google.com/android/repository/platform-34-ext7_r03.zip" -OutFile "$dl\platform.zip"
    Expand-Archive -Path "$dl\platform.zip" -DestinationPath (Join-Path $tools "platform") -Force
    Remove-Item -Recurse -Force $dl
}

if (Test-Path $build) { Remove-Item -Recurse -Force $build }
New-Item -ItemType Directory -Force -Path $build, $OutDir, "$build\gen", "$build\classes", "$build\dex" | Out-Null
if (-not (Test-Path "$app\assets\qrcode.min.js")) { throw "missing app\assets\qrcode.min.js" }
if (-not (Test-Path $keystore)) { throw "missing keystore: $keystore" }
$outApk = Join-Path $OutDir $apkName

Write-Host "[1/8] aapt2 compile"
& "$bt\aapt2.exe" compile --dir "$app\res" -o "$build\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "[2/8] aapt2 link"
& "$bt\aapt2.exe" link -o "$build\base.apk" -I $androidJar --manifest "$app\AndroidManifest.xml" -R "$build\res.zip" -A "$app\assets" --java "$build\gen" --min-sdk-version 21 --target-sdk-version 34 --version-code 1 --version-name "1.0.0" --auto-add-overlay
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "[3/8] javac"
$sources = @(Get-ChildItem "$build\gen" -Recurse -Filter "*.java" | ForEach-Object FullName) + @(Get-ChildItem "$app\java" -Recurse -Filter "*.java" | ForEach-Object FullName)
& javac -encoding UTF-8 -source 8 -target 8 -bootclasspath $androidJar -d "$build\classes" @sources
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[4/8] d8"
$classes = @(Get-ChildItem "$build\classes" -Recurse -Filter "*.class" | ForEach-Object FullName)
& "$bt\d8.bat" --release --lib $androidJar --min-api 21 --output "$build\dex" @classes
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "[5/8] add classes.dex"
python (Join-Path $root "scripts\add_dex.py") "$build\base.apk" "$build\dex\classes.dex" "$build\unsigned.apk"
if ($LASTEXITCODE -ne 0) { throw "add_dex failed" }

Write-Host "[6/8] zipalign"
& "$bt\zipalign.exe" -f -p 4 "$build\unsigned.apk" "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "[7/8] apksigner sign"
& "$bt\apksigner.bat" sign --ks $keystore --ks-key-alias qbang --ks-pass "pass:qbang2026" --key-pass "pass:qbang2026" --min-sdk-version 21 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out $outApk "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed" }

Write-Host "[8/8] verify"
& "$bt\apksigner.bat" verify --verbose --print-certs $outApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }
Write-Host "OK: $outApk"

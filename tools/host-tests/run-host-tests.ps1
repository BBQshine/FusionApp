# Host tests for pure-logic parts of the IDE. No device needed.
#
# Usage (from anywhere):
#   powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools\host-tests\run-host-tests.ps1
#   ... -SkipDexTests    # only the fast pure-Java tests
#
# The DEX tests use the current debug APK as real input; when it does not exist
# they are skipped instead of failing.
param(
    [switch]$SkipDexTests
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$jdk = 'C:\Program Files\Java\jdk-17'
$javac = Join-Path $jdk 'bin\javac.exe'
$java = Join-Path $jdk 'bin\java.exe'
$androidJar = 'D:\Android\Sdk\platforms\android-35\android.jar'
$libs = Join-Path $root 'app\libs'
$srcJava = Join-Path $root 'app\src\main\java'
$out = Join-Path $root 'build\host-tests\classes'
$annotationJar = Get-ChildItem (Join-Path $env:USERPROFILE '.gradle\caches\modules-2\files-2.1\androidx.annotation\annotation-jvm') -Recurse -Filter 'annotation-jvm-*.jar' -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1

if (-not (Test-Path $javac)) { throw "javac not found: $javac" }
if (-not (Test-Path $androidJar)) { throw "android.jar not found: $androidJar" }
if (-not $annotationJar) { throw "androidx.annotation annotation-jvm jar not found in Gradle cache; build :app once with Material 1.13 first" }
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Force -Path $out | Out-Null

$compileCp = "$androidJar;$libs\fusionapp-libs.jar;$libs\smali-dexlib2-3.0.9.jar;$libs\guava-31.1-android.jar;$($annotationJar.FullName)"
$sources = @(
    (Join-Path $srcJava 'net\fusionapp\core\IdePreviewGuard.java'),
    (Join-Path $srcJava 'net\fusionapp\core\util\FileUtil.java'),
    (Join-Path $srcJava 'net\fusionapp\project\DexRepartitioner.java'),
    (Join-Path $srcJava 'net\fusionapp\project\ProjectBuildConfig.java'),
    (Join-Path $srcJava 'net\fusionapp\project\ProjectPinOrder.java'),
    (Join-Path $srcJava 'net\fusionapp\project\PageGuardScript.java'),
    (Join-Path $PSScriptRoot 'ProjectPinOrderTest.java'),
    (Join-Path $PSScriptRoot 'PageGuardScriptTest.java'),
    (Join-Path $PSScriptRoot 'IdePreviewGuardTest.java'),
    (Join-Path $PSScriptRoot 'ProjectBuildConfigTest.java'),
    (Join-Path $PSScriptRoot 'SingleDexSkipTest.java'),
    (Join-Path $PSScriptRoot 'LibsRepartitionTest.java')
)
& $javac -encoding UTF-8 -proc:none -cp $compileCp -d $out @sources
if ($LASTEXITCODE -ne 0) { throw 'host test compilation failed' }

$runCp = "$out;$libs\*;$androidJar;$($annotationJar.FullName)"
$failed = $false
foreach ($test in @(
        'ProjectPinOrderTest',
        'PageGuardScriptTest',
        'net.fusionapp.core.IdePreviewGuardTest',
        'net.fusionapp.project.ProjectBuildConfigTest')) {
    Write-Host "=== $test"
    & $java -cp $runCp $test
    if ($LASTEXITCODE -ne 0) { $failed = $true }
}

if ($SkipDexTests) {
    Write-Host 'DEX repartition tests skipped (-SkipDexTests).'
} else {
    $apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
    if (-not (Test-Path $apk)) {
        Write-Host "DEX repartition tests SKIPPED: debug APK not found at $apk"
    } else {
        Write-Host "=== SingleDexSkipTest ($apk)"
        & $java -cp $runCp SingleDexSkipTest $apk (Join-Path $root 'build\host-tests\work-single')
        if ($LASTEXITCODE -ne 0) { $failed = $true }
        Write-Host "=== LibsRepartitionTest ($apk)"
        & $java -cp $runCp LibsRepartitionTest $apk 65536 1 (Join-Path $root 'build\host-tests\work-libs')
        if ($LASTEXITCODE -ne 0) { $failed = $true }
    }
}

if ($failed) {
    Write-Host 'HOST TESTS: FAILED'
    exit 1
}
Write-Host 'HOST TESTS: ALL PASSED'

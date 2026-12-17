$ErrorActionPreference = 'Stop'

# Rebuild the precompiled arm64-v8a LuaToSo loader template.
# The native source is tools/native/lua_to_so_loader.c.
$root = Split-Path -Parent $PSScriptRoot
$ndk = $env:ANDROID_NDK_HOME
if ([string]::IsNullOrWhiteSpace($ndk)) {
    $sdk = $env:ANDROID_HOME
    if ([string]::IsNullOrWhiteSpace($sdk)) { $sdk = 'D:\Android\Sdk' }
    $ndkRoot = Join-Path $sdk 'ndk'
    $ndk = Get-ChildItem $ndkRoot -Directory |
            Where-Object { $_.Name -match '^28\.' } |
            Sort-Object Name -Descending |
            Select-Object -First 1 -ExpandProperty FullName
}
if ([string]::IsNullOrWhiteSpace($ndk)) {
    throw 'Android NDK 28 not found. Set ANDROID_NDK_HOME.'
}

$clang = Join-Path $ndk 'toolchains\llvm\prebuilt\windows-x86_64\bin\aarch64-linux-android23-clang.cmd'
$luajava = Join-Path $root 'build\apktool\lib\arm64-v8a\libluajava.so'
$source = Join-Path $root 'tools\native\lua_to_so_loader.c'
$out = Join-Path $root 'build\lua_to_so_loader.so'
$asset = Join-Path $root 'app\src\main\assets\lua_to_so\loader-arm64-v8a.so'
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $asset) | Out-Null

# SYSV hash is required because the packer updates only that ELF hash table.
$clangArgs = @(
    '-shared', '-O2', '-fPIC', '-fvisibility=hidden',
    '-Wl,--hash-style=sysv', '-Wl,-z,max-page-size=16384',
    '-Wl,--gc-sections', '-Wl,--no-undefined', '-s',
    '-o', $out, $source, $luajava
)
& $clang @clangArgs
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Copy-Item $out $asset -Force
Write-Output "Built $asset ($((Get-Item $asset).Length) bytes)"

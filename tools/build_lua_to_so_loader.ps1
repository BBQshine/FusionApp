$ErrorActionPreference = 'Stop'

# Rebuild the precompiled LuaToSo loader templates for every ABI shipped by the
# IDE/template (arm64-v8a and armeabi-v7a). The native source is
# tools/native/lua_to_so_loader.c.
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

$source = Join-Path $root 'tools\native\lua_to_so_loader.c'
$targets = @(
    @{
        Abi = 'arm64-v8a'
        Clang = 'aarch64-linux-android23-clang.cmd'
        Intermediate = 'lua_to_so_loader_arm64-v8a.so'
        Asset = 'loader-arm64-v8a.so'
    },
    @{
        Abi = 'armeabi-v7a'
        Clang = 'armv7a-linux-androideabi23-clang.cmd'
        Intermediate = 'lua_to_so_loader_armeabi-v7a.so'
        Asset = 'loader-armeabi-v7a.so'
    }
)
$clangDir = Join-Path $ndk 'toolchains\llvm\prebuilt\windows-x86_64\bin'
foreach ($target in $targets) {
    $clang = Join-Path $clangDir $target.Clang
    # Link against the 32/64-bit libluajava.so from the IDE's active jniLibs
    # (the lib.zip replacement), not an old extracted copy.
    $luajava = Join-Path $root ("app\src\main\jniLibs\" + $target.Abi + "\libluajava.so")
    $out = Join-Path $root ("build\" + $target.Intermediate)
    $asset = Join-Path $root ("app\src\main\assets\lua_to_so\" + $target.Asset)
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
    Write-Output "Built $($target.Abi) loader: $asset ($((Get-Item $asset).Length) bytes)"
}

# Usage: .\backup.ps1 3
[CmdletBinding()]
param(
    [Parameter(Mandatory, Position = 0)]
    [ValidateRange(1, 2147483647)]
    [int] $Lab
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
if (-not $PSScriptRoot) { throw 'Run this script from a saved .ps1 file.' }

$root = $PSScriptRoot
$reports = Join-Path $root 'reports'
$tar = Get-Command tar.exe -CommandType Application -ErrorAction SilentlyContinue
$extension = if ($tar) { 'tar' } else { 'zip' }

function Assert-LocalPath([string] $Path) {
    $item = Get-Item -LiteralPath $Path -Force
    if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
        throw "Refusing to follow a link: $Path"
    }
}

function Get-SourceFiles([string] $RelativePath) {
    foreach ($item in Get-ChildItem -LiteralPath (Join-Path $root $RelativePath) -Force) {
        if ($item.Name -in @('build', '.gradle', '.kotlin', '.idea', '.git', '.cxx',
                '.externalNativeBuild', '.cache', 'local.properties', 'AGENTS.md', '.DS_Store')) {
            continue
        }
        Assert-LocalPath $item.FullName
        $relative = "$RelativePath/$($item.Name)"
        if ($item.PSIsContainer) {
            Get-SourceFiles $relative
        } else {
            $relative
        }
    }
}

function Get-BackupPath {
    $base = "grapevines-lab$Lab"
    $version = 0
    foreach ($item in Get-ChildItem -LiteralPath $reports -Force) {
        if ($item.Name -match "^$base(?:\.v([0-9]+))?\.(tar|zip)$") {
            $number = if ($Matches.ContainsKey(1)) { [long]$Matches[1] } else { 1L }
            $version = [Math]::Max([long]$version, $number)
        }
    }
    if ($version -gt 0) { $base += ".v$($version + 1)" }
    Join-Path $reports "$base.$extension"
}

function Assert-TestFiles([string[]] $Entries, [string[]] $Expected) {
    foreach ($file in $Expected) {
        if ($Entries -cnotcontains $file) { throw "Missing test file in archive: $file" }
    }
}

function Write-Tar([string] $Path, [string[]] $Files, [string[]] $Tests) {
    # Pass exact relative paths, including UTF-8 filenames, without a command-line length limit.
    $OutputEncoding = [Text.UTF8Encoding]::new($false)
    foreach ($file in $Files) {
        if ($file -match '[\r\n]') { throw "Invalid tar list entry: $file" }
    }
    $Files | & $tar.Source -cf $Path -C $root -T -
    if ($LASTEXITCODE -ne 0) { throw "tar creation failed ($LASTEXITCODE)" }
    $entries = @(& $tar.Source -tf $Path)
    Assert-TestFiles $entries $Tests
    if ($LASTEXITCODE -ne 0 -or $entries.Count -ne $Files.Count) {
        throw 'tar verification failed'
    }
}

function Write-Zip([string] $Path, [string[]] $Files, [string[]] $Tests) {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [IO.Compression.ZipFile]::Open($Path, [IO.Compression.ZipArchiveMode]::Create)
    try {
        foreach ($file in $Files) {
            [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $zip, (Join-Path $root $file), $file
            )
        }
    } finally {
        $zip.Dispose()
    }
    $check = [IO.Compression.ZipFile]::OpenRead($Path)
    try {
        Assert-TestFiles $check.Entries.FullName $Tests
        if ($check.Entries.Count -ne $Files.Count) { throw 'ZIP verification failed' }
    } finally {
        $check.Dispose()
    }
}

foreach ($directory in @('reports', 'app', 'app/src', 'app/src/test', 'app/src/androidTest',
        'gradle', 'gradle/wrapper')) {
    Assert-LocalPath (Join-Path $root $directory)
}

# Include build inputs only. Never traverse the project root or reports recursively.
$files = @(
    'build.gradle.kts'
    'settings.gradle.kts'
    'gradle.properties'
    'gradlew'
    'gradlew.bat'
    'gradle/libs.versions.toml'
    'gradle/gradle-daemon-jvm.properties'
    'gradle/wrapper/gradle-wrapper.jar'
    'gradle/wrapper/gradle-wrapper.properties'
    'app/build.gradle.kts'
)
foreach ($file in $files) {
    Assert-LocalPath (Join-Path $root $file)
}
$files += @(Get-SourceFiles 'app/src')
if ($files -notcontains 'app/src/main/AndroidManifest.xml') { throw 'Missing app manifest' }

# Check both test trees independently of the general source list.
$unitTests = @(Get-SourceFiles 'app/src/test')
$androidTests = @(Get-SourceFiles 'app/src/androidTest')
if (!$unitTests.Count) { throw 'No files found in app/src/test' }
if (!$androidTests.Count) { throw 'No files found in app/src/androidTest' }
$tests = $unitTests + $androidTests

$destination = Get-BackupPath
$partial = "$destination.$([Guid]::NewGuid().ToString('N')).partial"
if (Test-Path -LiteralPath $partial) { throw "Already exists: $partial" }
try {
    if ($tar) { Write-Tar $partial $files $tests } else { Write-Zip $partial $files $tests }
    # Move without overwrite, even if another run claimed this name in the meantime.
    [IO.File]::Move($partial, $destination)
    Write-Output "Saved $($files.Count) files: $destination"
    Write-Output "Verified test files: app/src/test = $($unitTests.Count), app/src/androidTest = $($androidTests.Count)"
} catch {
    throw "Backup failed. Check $partial. $($_.Exception.Message)"
}

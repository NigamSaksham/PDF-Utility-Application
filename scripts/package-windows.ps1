#Requires -Version 5.1
<#
.SYNOPSIS
    Packages the PDF Utility App into a portable app-image and a Windows installer.

.DESCRIPTION
    Prerequisites:
      - JDK 17 or 21 LTS installed and on PATH  (java, jlink, jpackage commands)
      - Maven 3.6+ on PATH  (mvn command)
      - WiX Toolset v3 on PATH for the .exe installer  (download from wixtoolset.org)
        If WiX is absent jpackage will produce an .msi instead.

    Outputs (relative to repo root):
      dist\PDF-Utility-App\            – portable app-image (zip and distribute)
      dist\PDF-Utility-App-1.0.0.exe   – Windows installer  (or .msi)

.EXAMPLE
    # Run from the repository root:
    .\scripts\package-windows.ps1

    # Override the app version:
    .\scripts\package-windows.ps1 -AppVersion "2.0.0"
#>

param(
    [string]$AppName    = "PDF-Utility-App",
    [string]$AppVersion = "1.0.0",
    [string]$Vendor     = "NigamSaksham",
    [string]$MainClass  = "com.saksham.pdftool.Main"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

# ── Paths ─────────────────────────────────────────────────────────────────────
$RepoRoot   = Split-Path -Parent $PSScriptRoot
$DistDir    = Join-Path $RepoRoot "dist"
$TargetDir  = Join-Path $RepoRoot "target"
$RuntimeDir = Join-Path $RepoRoot "runtime"
$FatJar     = Join-Path $TargetDir "$AppName-$AppVersion.jar"

# ── Helper ────────────────────────────────────────────────────────────────────
function Require-Command([string]$cmd) {
    if (-not (Get-Command $cmd -ErrorAction SilentlyContinue)) {
        Write-Error "Required command '$cmd' not found on PATH. Please install it and retry."
        exit 1
    }
}

# ── Step 0: Prerequisite checks ───────────────────────────────────────────────
Write-Host "=== Checking prerequisites ===" -ForegroundColor Cyan
Require-Command "java"
Require-Command "jlink"
Require-Command "jpackage"
Require-Command "mvn"

$javaVersionLine = (java -version 2>&1 | Select-String 'version "(\d+)') -replace '.*version "(\d+).*', '$1'
$javaVersionNum  = [int]$javaVersionLine
Write-Host "Detected Java major version: $javaVersionNum"
if ($javaVersionNum -lt 17) {
    Write-Error "JDK 17 or newer is required. Found version $javaVersionNum."
    exit 1
}

# ── Step 1: Build fat JAR (Maven Shade) ───────────────────────────────────────
Write-Host "`n=== Step 1: Building fat JAR ===" -ForegroundColor Cyan
Push-Location $RepoRoot
mvn --no-transfer-progress package -DskipTests
Pop-Location

if (-not (Test-Path $FatJar)) {
    Write-Error "Fat JAR not found at: $FatJar"
    exit 1
}
Write-Host "Fat JAR ready: $FatJar"

# ── Step 2: Create minimised runtime image (jlink) ────────────────────────────
Write-Host "`n=== Step 2: Creating runtime image (jlink) ===" -ForegroundColor Cyan

# Core modules required by Swing + FlatLaf + Apache PDFBox
$Modules = @(
    "java.desktop",       # Swing / AWT
    "java.logging",       # java.util.logging
    "java.prefs",         # java.util.prefs.Preferences  (UIHelper)
    "java.naming",        # JNDI – used transitively by Apache libs
    "java.management",    # JMX  – used transitively by Apache libs
    "java.xml",           # XML  – PDFBox uses SAX/DOM
    "java.datatransfer",  # clipboard (included in java.desktop but explicit)
    "jdk.crypto.ec",      # elliptic-curve crypto for PDF encryption
    "jdk.crypto.cryptoki" # PKCS#11 crypto provider
) -join ","

if (Test-Path $RuntimeDir) { Remove-Item $RuntimeDir -Recurse -Force }

jlink `
    --add-modules $Modules `
    --output      $RuntimeDir `
    --strip-debug `
    --no-header-files `
    --no-man-pages `
    --compress=2

Write-Host "Runtime image created: $RuntimeDir"

# ── Step 3: Stage input JAR in a temp directory ───────────────────────────────
$InputDir = Join-Path ([System.IO.Path]::GetTempPath()) "pdf-app-input"
if (Test-Path $InputDir) { Remove-Item $InputDir -Recurse -Force }
New-Item -ItemType Directory -Force -Path $InputDir | Out-Null
Copy-Item $FatJar -Destination $InputDir -Force
$JarFileName = Split-Path -Leaf $FatJar

# ── Step 4: Portable app-image ────────────────────────────────────────────────
Write-Host "`n=== Step 4: Creating portable app-image ===" -ForegroundColor Cyan

$AppImageDir = Join-Path $DistDir $AppName
if (Test-Path $AppImageDir) { Remove-Item $AppImageDir -Recurse -Force }
New-Item -ItemType Directory -Force -Path $DistDir | Out-Null

jpackage `
    --type         app-image `
    --name         $AppName `
    --input        $InputDir `
    --main-jar     $JarFileName `
    --main-class   $MainClass `
    --runtime-image $RuntimeDir `
    --app-version  $AppVersion `
    --vendor       $Vendor `
    --dest         $DistDir

Write-Host "Portable app-image created: $AppImageDir"

# ── Step 5: Windows installer (.exe preferred, .msi fallback) ─────────────────
Write-Host "`n=== Step 5: Creating Windows installer ===" -ForegroundColor Cyan

# jpackage --type exe requires WiX Toolset v3 on PATH.
# If WiX is not found, fall back to msi.
$InstallerType = if (Get-Command "candle" -ErrorAction SilentlyContinue) { "exe" } else {
    Write-Warning "WiX Toolset (candle/light) not found on PATH – producing .msi instead."
    Write-Warning "To produce a .exe installer, install WiX Toolset v3 from https://wixtoolset.org/ and re-run."
    "msi"
}

jpackage `
    --type          $InstallerType `
    --name          $AppName `
    --input         $InputDir `
    --main-jar      $JarFileName `
    --main-class    $MainClass `
    --runtime-image $RuntimeDir `
    --app-version   $AppVersion `
    --vendor        $Vendor `
    --dest          $DistDir `
    --win-shortcut `
    --win-menu `
    --win-dir-chooser

# ── Cleanup temp staging dir ──────────────────────────────────────────────────
Remove-Item $InputDir -Recurse -Force

# ── Summary ───────────────────────────────────────────────────────────────────
Write-Host "`n=== Packaging complete! ===" -ForegroundColor Green
Write-Host "Outputs in: $DistDir"
Write-Host "  Portable  : $AppImageDir"
Get-ChildItem $DistDir -Include "*.exe","*.msi" -File | ForEach-Object {
    Write-Host "  Installer : $($_.FullName)"
}

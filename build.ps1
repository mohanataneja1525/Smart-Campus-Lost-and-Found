# Compiles all Core Java source files into out/ (zero external libraries required)
$ErrorActionPreference = "Stop"

if (!(Test-Path "out")) {
    New-Item -ItemType Directory -Path "out" | Out-Null
}

$javaFiles = Get-ChildItem -Path "src" -Filter "*.java" -Recurse | ForEach-Object { $_.FullName }
if ($javaFiles.Count -eq 0) {
    Write-Error "No Java source files found under src/."
    exit 1
}

Write-Host "Compiling $($javaFiles.Count) Java source file(s)..."
& javac -encoding UTF-8 -d out $javaFiles
if ($LASTEXITCODE -ne 0) {
    Write-Error "Compilation failed with exit code $LASTEXITCODE"
    exit $LASTEXITCODE
}
Write-Host "Compilation succeeded -> out/"

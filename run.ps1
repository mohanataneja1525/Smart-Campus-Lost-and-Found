# Runs a Core Java main class in the terminal (default: Main)
param(
    [string]$MainClass = "Main"
)

$ErrorActionPreference = "Stop"

& java -cp out $MainClass
exit $LASTEXITCODE

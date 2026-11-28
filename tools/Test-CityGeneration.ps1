param([string]$TestDirectory = 'run-city-regression', [string]$PackModsDirectory = '')
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot -Parent
Set-Location -LiteralPath $project
$testPath = [IO.Path]::GetFullPath((Join-Path $project $TestDirectory))
if (!$testPath.StartsWith($project + [IO.Path]::DirectorySeparatorChar) -or (Test-Path -LiteralPath $testPath)) {
    throw 'Use a new test directory inside this source project. This runner never deletes or reuses a world.'
}
New-Item -Path (Join-Path $testPath 'config/crime') -ItemType Directory -Force | Out-Null
Set-Content -LiteralPath (Join-Path $testPath 'eula.txt') 'eula=true'
Set-Content -LiteralPath (Join-Path $testPath 'server.properties') "level-name=world`nlevel-seed=71173`nonline-mode=false`nserver-ip=127.0.0.1`nserver-port=25579`nview-distance=2`nsimulation-distance=2`nspawn-protection=0"
$env:GRADLE_USER_HOME = Join-Path $project '.gradle-user'
$phases = @('baseline','enabled','reloaded')
if ($PackModsDirectory) { $phases += 'compat' }
$phases += 'expanded'
foreach ($phase in $phases) {
    $enabled = if ($phase -eq 'baseline') { 'false' } else { 'true' }
    $max = if ($phase -eq 'expanded') { 2048 } else { 1024 }
    Set-Content -LiteralPath (Join-Path $testPath 'config/crime/crimeadditions-city-server.toml') @"
[cityGeneration]
enabled=$enabled
dimension="minecraft:overworld"
minX=-$max
maxXExclusive=$max
minZ=-$max
maxZExclusive=$max
"@
    $gradleArgs = @('runServer',"-PcityChecks=$phase","-PcityChecksDir=$TestDirectory",'-PwithoutJei','-x','createMinecraftArtifacts','--no-daemon','--no-configuration-cache','--no-problems-report')
    if ($PackModsDirectory) { $gradleArgs += "-PcityCompatModsDir=$PackModsDirectory" }
    $log = Join-Path $project "build/city-final-$phase.log"
    & ./gradlew.bat @gradleArgs *> $log
    if ($LASTEXITCODE -ne 0 -or !(Select-String -LiteralPath $log -SimpleMatch "CITY CHECKS PASSED: $phase" -Quiet)) {
        throw "City checks failed: $phase. See $log (a Minecraft crash can otherwise return exit code zero)."
    }
    Write-Output "Passed: $phase"
}

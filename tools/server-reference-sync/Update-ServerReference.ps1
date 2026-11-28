param(
    [Parameter(Mandatory=$true)][string]$ConfigPath,
    [switch]$ForceWorld
)
$ErrorActionPreference = 'Stop'
$mutex = New-Object Threading.Mutex($false, 'Local\CKServerReferenceExport')
if (-not $mutex.WaitOne(0)) {
    $mutex.Dispose()
    if ($ForceWorld) { throw 'Another export is already running. Wait until it finishes, then retry -ForceWorld.' }
    exit 0
}
try {
    $config = Get-Content -LiteralPath $ConfigPath -Raw | ConvertFrom-Json
    if ($ForceWorld -and -not $config.WorldExportEnabled) { throw 'World export is disabled in settings.json. Enable it before using -ForceWorld.' }
    $source = [IO.Path]::GetFullPath($config.Source).TrimEnd('\')
    $export = [IO.Path]::GetFullPath($config.ExportRoot).TrimEnd('\')
    if (-not (Test-Path -LiteralPath $source -PathType Container)) { throw 'Source is unavailable; existing export preserved.' }
    if ($source -eq $export -or $export.StartsWith($source + '\', [StringComparison]::OrdinalIgnoreCase) -or $source.StartsWith($export + '\', [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe source/export paths.' }
    $destination = Join-Path $export 'server-files'
    New-Item -ItemType Directory -Path $destination -Force | Out-Null
    $worldNames = @('world','world_nether','world_the_end')
    $configuredWorld = 'world'
    $propertiesPath = Join-Path $source 'server.properties'
    if (Test-Path -LiteralPath $propertiesPath) {
        foreach ($line in (Get-Content -LiteralPath $propertiesPath)) {
            if ($line -match '^\s*level-name\s*=\s*(.+)\s*$') {
                $worldNames += $Matches[1].Trim()
                $configuredWorld = $Matches[1].Trim()
            }
        }
    }
    $excludedNames = @($config.ExcludedDirectoryNames) + $worldNames
    $excludedPaths = New-Object 'System.Collections.Generic.List[string]'
    $allowed = New-Object 'System.Collections.Generic.HashSet[string]' ([StringComparer]::OrdinalIgnoreCase)
    $pending = New-Object 'System.Collections.Generic.Stack[string]'
    $pending.Push($source)
    while ($pending.Count -gt 0) {
        $directory = $pending.Pop()
        foreach ($entry in (Get-ChildItem -LiteralPath $directory -Force)) {
            if (($entry.Attributes -band [IO.FileAttributes]::ReparsePoint) -ne 0) {
                if ($entry.PSIsContainer) { $excludedPaths.Add($entry.FullName) }
                continue
            }
            if ($entry.PSIsContainer) {
                if ($entry.Name -in $excludedNames -or (Test-Path -LiteralPath (Join-Path $entry.FullName 'level.dat')) -or (Test-Path -LiteralPath (Join-Path $entry.FullName 'region') -PathType Container)) {
                    $excludedPaths.Add($entry.FullName)
                } else { $pending.Push($entry.FullName) }
            } elseif ($entry.Name -notin @($config.ExcludedFileNames) -and $entry.Name -ne 'server.properties') {
                [void]$allowed.Add($entry.FullName.Substring($source.Length + 1))
            }
        }
    }
    $logPath = Join-Path (Split-Path -Parent $ConfigPath) 'copy.log'
    $copyArgs = @($source,$destination,'/E','/COPY:DAT','/DCOPY:T','/R:1','/W:1','/XJ','/NP','/NFL','/NDL',"/LOG:$logPath",'/XF','server.properties') + @($config.ExcludedFileNames)
    if ($excludedPaths.Count -gt 0) { $copyArgs += '/XD'; $copyArgs += $excludedPaths.ToArray() }
    & "$env:SystemRoot\System32\robocopy.exe" @copyArgs | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "Robocopy failed ($LASTEXITCODE); cleanup skipped. See $logPath" }
    if (Test-Path -LiteralPath $propertiesPath) {
        $redacted = Get-Content -LiteralPath $propertiesPath | ForEach-Object {
            if ($_ -match '^\s*(rcon\.password|management-server-secret|text-filtering-config)\s*=') { ($_.Split('=')[0]) + '=REDACTED' } else { $_ }
        }
        $targetProperties = Join-Path $destination 'server.properties'
        $newText = ($redacted -join "`r`n") + "`r`n"
        if (-not (Test-Path -LiteralPath $targetProperties) -or [IO.File]::ReadAllText($targetProperties) -ne $newText) {
            [IO.File]::WriteAllText($targetProperties,$newText,(New-Object Text.UTF8Encoding($false)))
        }
        [void]$allowed.Add('server.properties')
    }
    # Delete stale exported files only. Never delete or modify any source file.
    foreach ($file in (Get-ChildItem -LiteralPath $destination -File -Recurse -Force)) {
        $absolute = [IO.Path]::GetFullPath($file.FullName)
        if (-not $absolute.StartsWith($destination + '\', [StringComparison]::OrdinalIgnoreCase)) { throw 'Export cleanup escaped its boundary.' }
        if (-not $allowed.Contains($absolute.Substring($destination.Length + 1))) { Remove-Item -LiteralPath $absolute -Force }
    }
    $worldStatePath = Join-Path (Split-Path -Parent $ConfigPath) 'world-state.json'
    $worldDue = $true
    if (-not $ForceWorld -and (Test-Path -LiteralPath $worldStatePath)) {
        $lastWorld = Get-Content -LiteralPath $worldStatePath -Raw | ConvertFrom-Json
        $worldDue = ([DateTime]::UtcNow - [DateTime]::Parse($lastWorld.CompletedAtUtc).ToUniversalTime()).TotalMinutes -ge [double]$config.WorldIntervalMinutes
    }
    if ($config.WorldExportEnabled -and $worldDue) {
        $worldSource = [IO.Path]::GetFullPath((Join-Path $source $configuredWorld)).TrimEnd('\')
        if (-not $worldSource.StartsWith($source + '\', [StringComparison]::OrdinalIgnoreCase)) { throw 'Configured world is outside the server directory.' }
        if (-not (Test-Path -LiteralPath (Join-Path $worldSource 'level.dat'))) { throw "World not found: $worldSource. Existing export preserved." }
        $jobRoot = Split-Path -Parent $ConfigPath
        $stage = Join-Path $jobRoot ('world-stage-' + [Guid]::NewGuid().ToString('N'))
        $worldTarget = Join-Path $export 'world-reference'
        $retired = Join-Path $jobRoot ('world-retired-' + [Guid]::NewGuid().ToString('N'))
        $started = [DateTime]::UtcNow.ToString('o')
        New-Item -ItemType Directory -Path $stage | Out-Null
        $worldArgs = @($worldSource,$stage,'/E','/COPY:DAT','/DCOPY:T','/R:1','/W:1','/XJ','/NP','/NFL','/NDL','/XF','session.lock',('/LOG:' + (Join-Path $jobRoot 'world-copy.log')))
        & "$env:SystemRoot\System32\robocopy.exe" @worldArgs | Out-Null
        if ($LASTEXITCODE -ge 8) { throw "World copy failed ($LASTEXITCODE); previous export preserved. Staging retained at $stage" }
        $worldStatus = @{
            StartedAtUtc = $started
            CompletedAtUtc = [DateTime]::UtcNow.ToString('o')
            Source = $worldSource
            ConsistentBackup = $false
            Note = 'Copied while server may be running; inspect as reference, not for exact inventory verification or recovery. Wait for Syncthing to finish, then copy locally before use.'
        }
        $worldStatus | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $stage 'REFERENCE-COPY.json') -Encoding UTF8
        if (Test-Path -LiteralPath $worldTarget) { Move-Item -LiteralPath $worldTarget -Destination $retired }
        try { Move-Item -LiteralPath $stage -Destination $worldTarget } catch {
            if (Test-Path -LiteralPath $retired) { Move-Item -LiteralPath $retired -Destination $worldTarget }
            throw
        }
        $worldStatus | ConvertTo-Json | Set-Content -LiteralPath $worldStatePath -Encoding UTF8
        if ($ForceWorld) { Write-Host ('World export completed: ' + $worldTarget) }
        if (Test-Path -LiteralPath $retired) {
            $retiredAbsolute = [IO.Path]::GetFullPath($retired)
            if (-not $retiredAbsolute.StartsWith([IO.Path]::GetFullPath($jobRoot).TrimEnd('\') + '\world-retired-', [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe retired-copy cleanup path.' }
            Remove-Item -LiteralPath $retiredAbsolute -Recurse -Force
        }
    }
    @{
        ExportedAtUtc = [DateTime]::UtcNow.ToString('o')
        Source = $source
        WorldIncluded = [bool]$config.WorldExportEnabled
        WorldStatus = $config.WorldExportNote
        Note = 'Rolling non-world reference, not an atomic server snapshot. Copy to a working folder before auditing.'
    } | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $export 'reference-status.json') -Encoding UTF8
} catch {
    if ($ForceWorld) { Write-Host $_ -ForegroundColor Red }
    $_ | Out-String | Add-Content -LiteralPath (Join-Path (Split-Path -Parent $ConfigPath) 'errors.log')
    exit 1
} finally {
    $mutex.ReleaseMutex()
    $mutex.Dispose()
}

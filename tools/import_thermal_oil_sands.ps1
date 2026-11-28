param(
    [string]$SourceJar = "$PSScriptRoot/../build/thermal-reference/thermal_foundation-1.18.2-9.2.2.58.jar"
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$root = Split-Path $PSScriptRoot -Parent
$resources = Join-Path $root 'src/main/resources'
$utf8 = [Text.UTF8Encoding]::new($false)
function Write-Json($path, $value) {
    [IO.Directory]::CreateDirectory((Split-Path $path -Parent)) | Out-Null
    [IO.File]::WriteAllText($path, ($value | ConvertTo-Json -Depth 50) + "`n", $utf8)
}
$archive = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $SourceJar))
try {
    $manifest = [ordered]@{}
    foreach ($block in @('oil_sand', 'oil_red_sand')) {
        foreach ($source in @("assets/thermal/blockstates/$block.json", "assets/thermal/models/block/$block.json",
                "assets/thermal/models/item/$block.json", "assets/thermal/textures/block/$block.png",
                "data/thermal/loot_tables/blocks/$block.json")) {
            $entry = $archive.GetEntry($source)
            if (!$entry) { throw "Missing source asset: $source" }
            $stream = $entry.Open()
            $memory = [IO.MemoryStream]::new()
            try { $stream.CopyTo($memory); $bytes = $memory.ToArray() }
            finally { $stream.Dispose(); $memory.Dispose() }
            $target = $source.Replace('assets/thermal/', 'assets/crimeadditions/').Replace('data/thermal/loot_tables/', 'data/crimeadditions/loot_table/')
            $path = Join-Path $resources $target
            [IO.Directory]::CreateDirectory((Split-Path $path -Parent)) | Out-Null
            if ($source.EndsWith('.json')) {
                [IO.File]::WriteAllText($path, $utf8.GetString($bytes).Replace('thermal:', 'crimeadditions:') + "`n", $utf8)
            } else { [IO.File]::WriteAllBytes($path, $bytes) }
            $manifest[$source] = [ordered]@{
                source_jar = Split-Path $SourceJar -Leaf
                target = $target
                sha256_source = [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($bytes)).ToLowerInvariant()
            }
        }
    }
    $langPath = Join-Path $resources 'assets/crimeadditions/lang/en_us.json'
    $lang = Get-Content -Raw $langPath | ConvertFrom-Json -AsHashtable
    $reader = [IO.StreamReader]::new($archive.GetEntry('assets/thermal/lang/en_us.json').Open())
    try { $sourceLang = $reader.ReadToEnd() | ConvertFrom-Json -AsHashtable }
    finally { $reader.Dispose() }
    foreach ($block in @('oil_sand', 'oil_red_sand')) {
        $lang["block.crimeadditions.$block"] = $sourceLang["block.thermal.$block"]
    }
    Write-Json $langPath $lang
    $tagPath = Join-Path $resources 'data/minecraft/tags/block/mineable/shovel.json'
    $tag = Get-Content -Raw $tagPath | ConvertFrom-Json -AsHashtable
    $tag.values = @(@($tag.values) + @('crimeadditions:oil_sand', 'crimeadditions:oil_red_sand') | Select-Object -Unique)
    Write-Json $tagPath $tag
    Write-Json (Join-Path $root 'art/reference/thermal-oil-sands-import.json') $manifest
    Write-Output 'Imported Oil Sand and Red Oil Sand; original PNG bytes preserved.'
} finally { $archive.Dispose() }

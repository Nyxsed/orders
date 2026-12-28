# Generates app/src/main/assets/army_orders.txt from the official Corvus Belli army API.
# Each line maps an army-code member (unit-group-option) to its order counts:
# regular,irregular,impetuous,tactical,lieutenant.
param(
    [string]$OutPath = (Join-Path $PSScriptRoot '..\app\src\main\assets\army_orders.txt')
)

$ErrorActionPreference = 'Stop'
$headers = @{
    Origin  = 'https://infinityuniverse.com'
    Referer = 'https://infinityuniverse.com/'
}

$meta = Invoke-RestMethod -Uri 'https://api.corvusbelli.com/army/infinity/en/metadata' -Headers $headers
$ids = $meta.factions.id | Sort-Object -Unique

$outDir = Split-Path -Parent $OutPath
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$sb = [System.Text.StringBuilder]::new()
$version = $null
$totalLines = 0

foreach ($id in $ids) {
    $data = Invoke-RestMethod -Uri "https://api.corvusbelli.com/army/units/en/$id" -Headers $headers
    if ($data.version -and (-not $version -or [string]$data.version -gt [string]$version)) { $version = [string]$data.version }

    $entries = @{}
    foreach ($u in $data.units) {
        foreach ($o in $u.options) {
            if ($null -eq $o) { continue }
            $counts = @{ REGULAR = 0; IRREGULAR = 0; IMPETUOUS = 0; TACTICAL = 0; LIEUTENANT = 0 }
            foreach ($ord in $o.orders) {
                if ($counts.ContainsKey($ord.type)) {
                    $counts[$ord.type] = $counts[$ord.type] + [int]$ord.total
                }
            }
            $entries["$($u.id)-0-$($o.id)"] = "$($counts.REGULAR),$($counts.IRREGULAR),$($counts.IMPETUOUS),$($counts.TACTICAL),$($counts.LIEUTENANT)"
        }
        foreach ($pg in $u.profileGroups) {
            foreach ($o in $pg.options) {
                if ($null -eq $o) { continue }
                $counts = @{ REGULAR = 0; IRREGULAR = 0; IMPETUOUS = 0; TACTICAL = 0; LIEUTENANT = 0 }
                foreach ($ord in $o.orders) {
                    if ($counts.ContainsKey($ord.type)) {
                        $counts[$ord.type] = $counts[$ord.type] + [int]$ord.total
                    }
                }
                $entries["$($u.id)-$($pg.id)-$($o.id)"] = "$($counts.REGULAR),$($counts.IRREGULAR),$($counts.IMPETUOUS),$($counts.TACTICAL),$($counts.LIEUTENANT)"
            }
        }
    }

    [void]$sb.AppendLine("[$id]")
    foreach ($key in ($entries.Keys | Sort-Object)) {
        [void]$sb.AppendLine("$key $($entries[$key])")
        $totalLines++
    }
}

$content = "# version=$version`n" + $sb.ToString()
[System.IO.File]::WriteAllText($OutPath, $content, [System.Text.UTF8Encoding]::new($false))
Write-Host "Wrote $totalLines entries to $OutPath"

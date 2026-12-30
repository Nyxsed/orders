# Generates the offline unit catalog for the app from the official Corvus Belli army API.
# Also fetches short keyword descriptions from infinitythewiki.com (MediaWiki API).
# Output: app/src/main/assets/army_catalog.txt and app/src/main/assets/army_data_version.txt
param(
    [string]$OutPath = (Join-Path $PSScriptRoot '..\app\src\main\assets\army_catalog.txt'),
    [string]$VersionPath = (Join-Path $PSScriptRoot '..\app\src\main\assets\army_data_version.txt')
)

$ErrorActionPreference = 'Stop'
$headers = @{
    Origin  = 'https://infinityuniverse.com'
    Referer = 'https://infinityuniverse.com/'
}

function Sanitize([string]$value, [int]$maxLength = 0) {
    if ($null -eq $value) { return '' }
    $v = $value -replace '[|\r\n]+', ' ' -replace '\s+', ' '
    $v = $v.Trim()
    if ($maxLength -gt 0 -and $v.Length -gt $maxLength) {
        $v = $v.Substring(0, $maxLength - 1).TrimEnd() + '…'
    }
    return $v
}

function Get-WikiTitle([string]$url) {
    if (-not $url) { return $null }
    try {
        $uri = [System.Uri]$url
        $segment = $uri.AbsolutePath.Trim('/')
        if (-not $segment) { return $null }
        $segment = $segment.Substring($segment.LastIndexOf('/') + 1)
        return [System.Uri]::UnescapeDataString($segment) -replace '_', ' '
    } catch {
        return $null
    }
}

function Convert-WikiToText([string]$text) {
    if (-not $text) { return '' }
    $t = $text
    $t = [regex]::Replace($t, '(?s)<!--.*?-->', ' ')
    for ($i = 0; $i -lt 8; $i++) {
        $next = [regex]::Replace($t, '(?s)\{\{[^{}]*\}\}', ' ')
        if ($next -eq $t) { break }
        $t = $next
    }
    $t = [regex]::Replace($t, '(?i)\[\[Category:[^\]]*\]\]', ' ')
    $t = [regex]::Replace($t, '(?i)\[\[File:[^\]]*\]\]', ' ')
    $t = [regex]::Replace($t, '\[\[[^\]|]+\|([^\]]+)\]\]', '$1')
    $t = [regex]::Replace($t, '\[\[([^\]]+)\]\]', '$1')
    $t = [regex]::Replace($t, '\[https?://\S+\s+([^\]]+)\]', '$1')
    $t = [regex]::Replace($t, '\[https?://\S+\]', ' ')
    $t = [regex]::Replace($t, '(?m)^\s*==+.*$', ' ')
    $t = [regex]::Replace($t, '(?m)^\s*\|.*$', ' ')
    $t = [regex]::Replace($t, "'''''|'''|''", '')
    $t = [regex]::Replace($t, '<[^>]+>', ' ')
    $t = [System.Net.WebUtility]::HtmlDecode($t)
    $t = [regex]::Replace($t, '\s+', ' ').Trim()
    return $t
}

function Limit-Text([string]$text, [int]$maxLength = 520) {
    if (-not $text) { return '' }
    if ($text.Length -le $maxLength) { return $text }
    $cut = $text.Substring(0, $maxLength)
    $lastSpace = $cut.LastIndexOf(' ')
    if ($lastSpace -gt 40) { $cut = $cut.Substring(0, $lastSpace) }
    return $cut.TrimEnd() + '…'
}

function Format-ExtraName([string]$name, [string]$type) {
    $clean = ((Sanitize $name) -replace '[~;]', ' ').Trim()
    if ($type -ne 'DISTANCE') { return $clean }
    $num = 0.0
    $raw = $clean -replace '\+', ''
    $parsed = [double]::TryParse($raw, [System.Globalization.NumberStyles]::Float, [System.Globalization.CultureInfo]::InvariantCulture, [ref]$num)
    if (-not $parsed) { return $clean }
    $inches = $num / 2.5
    $rounded = [Math]::Round($inches)
    if ([Math]::Abs($inches - $rounded) -lt 0.01) {
        $str = [string][int]$rounded
    } else {
        $str = $inches.ToString('0.#', [System.Globalization.CultureInfo]::InvariantCulture)
    }
    $prefix = if ($clean.StartsWith('+') -or $inches -gt 0) { '+' } else { '' }
    return ($prefix + $str + '"')
}

function Add-ExtrasFromItems($items, $extraMap, $target) {
    foreach ($item in @($items)) {
        if ($null -eq $item -or $null -eq $item.id) { continue }
        $id = [int]$item.id
        $values = @()
        foreach ($exId in @($item.extra)) {
            if ($null -eq $exId) { continue }
            $key = [int]$exId
            if ($extraMap.ContainsKey($key)) { $values += $extraMap[$key] }
        }
        if ($values.Count -eq 0) { continue }
        if (-not $target.ContainsKey($id)) {
            $target[$id] = [System.Collections.Generic.SortedSet[string]]::new()
        }
        foreach ($v in $values) {
            if ($v) { [void]$target[$id].Add([string]$v) }
        }
    }
}

function Get-ShortDescription([string]$wikitext, [int]$maxLength = 180) {
    $clean = Convert-WikiToText $wikitext
    if (-not $clean) { return '' }
    $cut = Limit-Text $clean $maxLength
    return $cut
}

function Get-EffectDescription([string]$wikitext, [int]$maxLength = 520) {
    if (-not $wikitext) { return '' }
    $m = [regex]::Match($wikitext, '(?s)\{\{effects\}\}(.*?)(?=\{\{[a-z0-9_-]+-end\}\}|\{\{remember|\{\{see-also|\{\{faq|\{\{advice|\z)')
    if ($m.Success) {
        $body = $m.Groups[1].Value
        $bullets = @()
        foreach ($line in ($body -split "`n")) {
            $l = $line.Trim()
            if ($l.StartsWith('*')) {
                $clean = Convert-WikiToText ($l.Substring(1).Trim())
                if ($clean) { $bullets += $clean }
            }
        }
        if ($bullets.Count -gt 0) {
            return Limit-Text ($bullets -join ' • ') $maxLength
        }
        $clean = Convert-WikiToText $body
        if ($clean) { return Limit-Text $clean $maxLength }
    }
    return Get-ShortDescription $wikitext $maxLength
}

$manualDescriptions = @{
    'no cube' = 'This Trooper does not have a Cube.'
    'not impetuous' = 'This Trooper is not Impetuous.'
    'mechanical transmutation' = 'Allows the Trooper to switch between its profiles and loadouts during the game.'
    'surface' = 'Surface environment/deployment keyword; see mission rules.'
    'deepspace' = 'Deepspace environment keyword; see mission rules.'
    'journalist l1' = 'Journalist Special Skill, level 1.'
    'journalist l2' = 'Journalist Special Skill, level 2.'
    'journalist' = 'Journalist Special Skill.'
    'civvie' = 'Civilian character; see scenario rules.'
    'old spec-ops' = 'Legacy Spec-Ops profile from an earlier edition.'
    'auxiliar' = 'Auxiliar Special Skill; see the unit rules.'
    'cc=21' = 'Spec-Ops profile with CC characteristic 21.'
    'bs=12' = 'Spec-Ops profile with BS characteristic 12.'
    'bs=11' = 'Spec-Ops profile with BS characteristic 11.'
    'bts=3' = 'Spec-Ops profile with BTS characteristic 3.'
    'infinity team-ops' = 'Team-Ops profile; see the Infinity Team-Ops rules.'
    'tinbot: ecm guided' = 'TinBot equipped with a Guided ECM.'
    'tinbot (repeater)' = 'TinBot that functions as a Repeater.'
    'adhesive' = 'Non-lethal Adhesive ammunition that applies the Adhesive state instead of wounds.'
    'n/ap/exp' = 'Combined ammunition: Normal, Armour Piercing and Explosive.'
    'n+e/m' = 'Combined ammunition: Normal and Electromagnetic.'
    'monofilament' = 'Monofilament special ammunition.'
    'viral' = 'Viral special ammunition.'
    'e/m2' = 'Enhanced Electromagnetic ammunition.'
    'n/ap' = 'Combined ammunition: Normal and Armour Piercing.'
    'n/t2' = 'Combined ammunition: Normal and T2.'
    'ap/da' = 'Combined ammunition: Armour Piercing and Double Action.'
    'n+em' = 'Combined ammunition: Normal and Electromagnetic.'
    'n/ap/da' = 'Combined ammunition: Normal, Armour Piercing and Double Action.'
    'flash' = 'Non-lethal Flash ammunition.'
    'dep. repeater' = 'Deployable Repeater equipment.'
    'nanotec' = 'Nanotechnological special ammunition.'
    'ap/fire' = 'Combined ammunition: Armour Piercing and Fire.'
    'swarm' = 'Swarm special ammunition.'
    'k1' = 'K1 special ammunition.'
    'breaker' = 'Breaker special ammunition.'
    'nimbus' = 'Nimbus special ammunition.'
    'ap/shock' = 'Combined ammunition: Armour Piercing and Shock.'
    'pheromonic' = 'Pheromonic special ammunition.'
    'ap/shock/da' = 'Combined ammunition: Armour Piercing, Shock and Double Action.'
    'ap+t2' = 'Combined ammunition: Armour Piercing and T2.'
    'fire' = 'Incendiary Fire ammunition.'
    '[*]' = 'Weapon profile marker [*]; see Infinity rules.'
    '[**]' = 'Weapon profile marker [**]; see Infinity rules.'
    '[***]' = 'Weapon profile marker [***]; see Infinity rules.'
    'disposable (1)' = 'Disposable weapon or Equipment: can be used once per game, then it is removed.'
    'disposable (2)' = 'Disposable weapon or Equipment: can be used twice per game, then it is removed.'
    'disposable (3)' = 'Disposable weapon or Equipment: can be used three times per game, then it is removed.'
}

function Fetch-WikiPages([string[]]$titles) {
    $result = @{}
    $unique = @($titles | Where-Object { $_ } | Sort-Object -Unique)
    for ($i = 0; $i -lt $unique.Count; $i += 20) {
        $batch = $unique[$i..([Math]::Min($i + 19, $unique.Count - 1))]
        try {
            $query = [System.Uri]::EscapeDataString(($batch -join '|'))
            $url = "https://infinitythewiki.com/api.php?action=query&prop=revisions&rvprop=content&rvslots=main&redirects=1&format=json&titles=$query"
            $response = Invoke-RestMethod -Uri $url -TimeoutSec 40
            $pages = @{}
            foreach ($page in $response.query.pages.PSObject.Properties.Value) {
                $revisions = $page.PSObject.Properties['revisions']
                if ($null -eq $revisions -or -not $revisions.Value -or $revisions.Value.Count -eq 0) { continue }
                $content = $page.revisions[0].slots.main.'*'
                if ($content) { $pages[$page.title] = $content }
            }
            $alias = @{}
            if ($response.query.PSObject.Properties['normalized'] -and $response.query.normalized) {
                foreach ($n in $response.query.normalized) { $alias[$n.from] = $n.to }
            }
            if ($response.query.PSObject.Properties['redirects'] -and $response.query.redirects) {
                foreach ($r in $response.query.redirects) { $alias[$r.from] = $r.to }
            }
            foreach ($title in $batch) {
                $resolved = $title
                for ($j = 0; $j -lt 5; $j++) {
                    if ($alias.ContainsKey($resolved)) { $resolved = $alias[$resolved] } else { break }
                }
                if ($pages.ContainsKey($resolved)) {
                    $result[$title] = $pages[$resolved]
                } elseif ($pages.ContainsKey($title)) {
                    $result[$title] = $pages[$title]
                }
            }
        } catch {
            Write-Warning "Wiki fetch failed for batch starting '$($batch[0])': $($_.Exception.Message)"
        }
    }
    return $result
}

$meta = Invoke-RestMethod -Uri 'https://api.corvusbelli.com/army/infinity/en/metadata' -Headers $headers
$factionIds = $meta.factions.id | Sort-Object -Unique

# Preserve Russian keyword descriptions from the existing catalog when regenerating.
$existingRuDescriptions = @{}
if (Test-Path $OutPath) {
    $currentSection = ''
    foreach ($raw in [System.IO.File]::ReadAllLines($OutPath)) {
        $line = $raw.Trim()
        if (-not $line -or $line.StartsWith('#')) { continue }
        if ($line.StartsWith('[') -and $line.EndsWith(']')) {
            $currentSection = $line.Substring(1, $line.Length - 2)
            continue
        }
        $parts = $line -split '\|'
        if ($currentSection -in @('chars', 'skills', 'equips', 'ammo')) {
            if ($parts.Count -ge 5 -and $parts[4]) {
                $existingRuDescriptions["$currentSection|$($parts[0])"] = $parts[4]
            }
        } elseif ($currentSection -eq 'weapon_props') {
            if ($parts.Count -ge 3 -and $parts[2]) {
                $existingRuDescriptions["weapon_props|$($parts[0])"] = $parts[2]
            }
        }
    }
}
function Get-ExistingRu([string]$section, [string]$key) {
    $lookup = "$section|$key"
    if ($existingRuDescriptions.ContainsKey($lookup)) { return [string]$existingRuDescriptions[$lookup] }
    return ''
}

$types = @{}
$categories = @{}
$chars = @{}
$units = @{}
$versions = @{}
$fireteamLimitLines = @()
$fireteamTableLines = @()
$unitSkillExtraLines = [System.Collections.Generic.List[string]]::new()
$unitWeaponExtraLines = [System.Collections.Generic.List[string]]::new()

foreach ($sectorialId in $factionIds) {
    $data = Invoke-RestMethod -Uri "https://api.corvusbelli.com/army/units/en/$sectorialId" -Headers $headers
    if ($data.version) { $versions[$sectorialId] = $data.version }
    foreach ($f in $data.filters.type) { if ($f.id -ne $null) { $types[[int]$f.id] = [string]$f.name } }
    foreach ($f in $data.filters.category) { if ($f.id -ne $null) { $categories[[int]$f.id] = [string]$f.name } }
    foreach ($f in $data.filters.chars) { if ($f.id -ne $null) { $chars[[int]$f.id] = @{ name = [string]$f.name; wiki = $f.wiki } } }

    $extraMap = @{}
    if ($data.filters.extras) {
        foreach ($f in $data.filters.extras) {
            if ($null -ne $f.id) {
                $extraMap[[int]$f.id] = Format-ExtraName ([string]$f.name) ([string]$f.type)
            }
        }
    }

    if ($data.fireteamChart) {
        $spec = $data.fireteamChart.spec
        if ($spec) {
            $limits = @()
            foreach ($ftType in @('CORE', 'HARIS', 'DUO')) {
                $prop = $spec.PSObject.Properties[$ftType]
                if ($null -ne $prop) { $limits += "$ftType=$([int]$prop.Value)" }
            }
            if ($limits.Count -gt 0) { $fireteamLimitLines += "$sectorialId|$($limits -join ';')" }
        }
        foreach ($tm in @($data.fireteamChart.teams)) {
            if ($null -eq $tm) { continue }
            $tableName = (Sanitize ([string]$tm.name)) -replace '[;~]', ' '
            $typesList = @($tm.type | Where-Object { $_ }) -join ','
            $rows = @()
            foreach ($r in @($tm.units)) {
                if ($null -eq $r) { continue }
                $slug = (Sanitize ([string]$r.slug)) -replace '[;~]', ' '
                $rowName = (Sanitize ([string]$r.name)) -replace '[;~]', ' '
                $minVal = if ($null -ne $r.min) { [int]$r.min } else { 0 }
                $maxVal = if ($null -ne $r.max) { [int]$r.max } else { 0 }
                $reqFlag = if ($r.required) { 1 } else { 0 }
                $ftoText = "$($r.name) $($r.comment)"
                $ftoFlag = if ($ftoText -match '(?i)\bFTO\b') { 1 } else { 0 }
                $rowComment = (Sanitize ([string]$r.comment)) -replace '[;~|]', ' '
                $rows += "$slug~$rowName~$minVal~$maxVal~$reqFlag~$ftoFlag~$rowComment"
            }
            $fireteamTableLines += "$sectorialId|$tableName|$typesList|$($rows -join ';')"
        }
    }

    $unitList = @($data.units)
    if ($data.reinforcements) { $unitList += @($data.reinforcements) }

    foreach ($u in $unitList) {
        $makeStats = {
            param($profile)
            if (-not $profile) { return '' }
            $move = if ($profile.move -and $profile.move.Count -ge 2) { "$($profile.move[0])-$($profile.move[1])" } else { '-' }
            $val = { param($x) if ($null -eq $x -or $x -eq -1) { '-' } else { [string]$x } }
            return "MOV $move · CC $(& $val $profile.cc) · BS $(& $val $profile.bs) · PH $(& $val $profile.ph) · WIP $(& $val $profile.wip) · ARM $(& $val $profile.arm) · BTS $(& $val $profile.bts) · W $(& $val $profile.w)"
        }

        $addUnit = {
            param($key, $optionName, $points, $swc, $typeId, $categoryId, $profiles, $option, $extraMap)
            if ($units.ContainsKey($key)) { return }
            $primary = $profiles | Select-Object -First 1
            $skillIds = [System.Collections.Generic.SortedSet[int]]::new()
            $charIds = [System.Collections.Generic.SortedSet[int]]::new()
            $equipIds = [System.Collections.Generic.SortedSet[int]]::new()
            $weaponIds = [System.Collections.Generic.SortedSet[int]]::new()
            $skillExtras = @{}
            $weaponExtras = @{}

            foreach ($p in $profiles) {
                foreach ($s in $p.skills) { if ($s.id -ne $null) { [void]$skillIds.Add([int]$s.id) } }
                foreach ($c in $p.chars) { if ($c -ne $null) { [void]$charIds.Add([int]$c) } }
                foreach ($e in $p.equip) { if ($e.id -ne $null) { [void]$equipIds.Add([int]$e.id) } }
                foreach ($w in $p.weapons) { if ($w.id -ne $null) { [void]$weaponIds.Add([int]$w.id) } }
                Add-ExtrasFromItems $p.skills $extraMap $skillExtras
                Add-ExtrasFromItems $p.weapons $extraMap $weaponExtras
            }
            if ($option) {
                foreach ($s in $option.skills) { if ($s.id -ne $null) { [void]$skillIds.Add([int]$s.id) } }
                foreach ($c in $option.chars) { if ($c -ne $null) { [void]$charIds.Add([int]$c) } }
                foreach ($e in $option.equip) { if ($e.id -ne $null) { [void]$equipIds.Add([int]$e.id) } }
                foreach ($w in $option.weapons) { if ($w.id -ne $null) { [void]$weaponIds.Add([int]$w.id) } }
                Add-ExtrasFromItems $option.skills $extraMap $skillExtras
                Add-ExtrasFromItems $option.weapons $extraMap $weaponExtras
            }
            foreach ($kv in ($skillExtras.GetEnumerator() | Sort-Object { $_.Key })) {
                $values = @($kv.Value)
                if ($values.Count -gt 0) {
                    $unitSkillExtraLines.Add("$key|$($kv.Key)|$($values -join '~')")
                }
            }
            foreach ($kv in ($weaponExtras.GetEnumerator() | Sort-Object { $_.Key })) {
                $values = @($kv.Value)
                if ($values.Count -gt 0) {
                    $unitWeaponExtraLines.Add("$key|$($kv.Key)|$($values -join '~')")
                }
            }

            $stats = & $makeStats $primary
            $fields = @(
                (Sanitize $u.name),
                (Sanitize $optionName),
                [string]$points,
                (Sanitize ([string]$swc)),
                $(if ($typeId -ne $null) { [string]$typeId } else { '' }),
                $(if ($categoryId -ne $null) { [string]$categoryId } else { '' }),
                (Sanitize $stats),
                ($skillIds -join ','),
                ($charIds -join ','),
                ($equipIds -join ','),
                ($weaponIds -join ','),
                ((Sanitize ([string]$u.slug)) -replace ';', ' ')
            )
            $units[$key] = $fields -join '|'
        }

        foreach ($pg in $u.profileGroups) {
            $profiles = @($pg.profiles)
            foreach ($o in $pg.options) {
                if ($null -eq $o) { continue }
                $key = "$($u.id)-$($pg.id)-$($o.id)"
                $typeId = if ($profiles.Count -gt 0) { $profiles[0].type } else { $null }
                & $addUnit $key $o.name $o.points $o.swc $typeId $pg.category $profiles $o $extraMap
            }
        }
        foreach ($o in $u.options) {
            if ($null -eq $o) { continue }
            $key = "$($u.id)-0-$($o.id)"
            $profiles = @()
            if ($u.profileGroups.Count -gt 0) { $profiles = @($u.profileGroups[0].profiles) }
            $typeId = if ($profiles.Count -gt 0) { $profiles[0].type } else { $null }
            $categoryId = if ($u.profileGroups.Count -gt 0) { $u.profileGroups[0].category } else { $null }
            & $addUnit $key $o.name $o.points $o.swc $typeId $categoryId $profiles $o $extraMap
        }
    }
}

# ---------- Weapons ----------
$ammoById = @{}
foreach ($a in $meta.ammunitions) { $ammoById[[int]$a.id] = [string]$a.name }

$weaponLines = @()
foreach ($w in $meta.weapons) {
    $rangePart = ''
    if ($w.distance) {
        $bands = @()
        foreach ($prop in $w.distance.PSObject.Properties) {
            $band = $prop.Value
            if ($null -ne $band -and $null -ne $band.max) { $bands += [pscustomobject]@{ max = [int]$band.max; mod = [string]$band.mod } }
        }
        $rangePart = (($bands | Sort-Object max | ForEach-Object { "$($_.max):$($_.mod)" }) -join ';')
    }
    $ammoName = if ($null -ne $w.ammunition -and $ammoById.ContainsKey([int]$w.ammunition)) { $ammoById[[int]$w.ammunition] } else { '' }
    $props = @($w.properties | Where-Object { $_ } | ForEach-Object { Sanitize ([string]$_) })
    $fields = @(
        [string]$w.id,
        (Sanitize ([string]$w.name)),
        (Sanitize ([string]$w.type)),
        (Sanitize ([string]$w.burst)),
        (Sanitize ([string]$w.damage)),
        (Sanitize ([string]$w.saving)),
        (Sanitize ([string]$w.savingNum)),
        (Sanitize $ammoName),
        (Sanitize ([string]$w.mode)),
        (Sanitize $rangePart),
        ($props -join ';')
    )
    $weaponLines += ($fields -join '|')
}

# ---------- Wiki descriptions ----------
$traitsPage = Fetch-WikiPages @('Traits')
$traitDescriptions = @{}
if ($traitsPage.ContainsKey('Traits')) {
    $traitText = $traitsPage['Traits']
    $matches = [regex]::Matches($traitText, '(?ms)^===\s*(.*?)\s*===\s*(.*?)(?=^===|\z)')
    foreach ($m in $matches) {
        $header = $m.Groups[1].Value.Trim()
        $body = $m.Groups[2].Value
        $name = $header
        if ($name -match '\[\[[^\]|]+\|([^\]]+)\]\]') { $name = $Matches[1] }
        elseif ($name -match '\[\[([^\]]+)\]\]') { $name = $Matches[1] }
        $name = (Sanitize $name).ToLowerInvariant()
        if ($name) { $traitDescriptions[$name] = Get-ShortDescription $body 450 }
    }
}

$wikiTitles = @()
foreach ($s in $meta.skills) { $t = Get-WikiTitle $s.wiki; if ($t) { $wikiTitles += $t } }
foreach ($e in $meta.equips) { $t = Get-WikiTitle $e.wiki; if ($t) { $wikiTitles += $t } }
foreach ($a in $meta.ammunitions) { $t = Get-WikiTitle $a.wiki; if ($t) { $wikiTitles += $t } }
foreach ($c in $chars.Values) { $t = Get-WikiTitle $c.wiki; if ($t) { $wikiTitles += $t } }
$wikiTitles += 'Traits'
$wikiPages = Fetch-WikiPages $wikiTitles

$searchTitleCache = @{}
function Find-WikiTitle([string]$name) {
    if (-not $name) { return $null }
    if ($searchTitleCache.ContainsKey($name)) { return $searchTitleCache[$name] }
    $found = $null
    try {
        $query = [System.Uri]::EscapeDataString($name)
        $url = "https://infinitythewiki.com/api.php?action=query&list=search&srsearch=$query&srlimit=1&format=json"
        $response = Invoke-RestMethod -Uri $url -TimeoutSec 30
        if ($response.query -and $response.query.search -and $response.query.search.Count -gt 0) {
            $found = $response.query.search[0].title
        }
    } catch {
        # ignore search errors, fallback description will be empty
    }
    $searchTitleCache[$name] = $found
    return $found
}

function Get-ManualDescription([string]$name) {
    if (-not $name) { return '' }
    $key = (Sanitize $name).ToLowerInvariant()
    if ($manualDescriptions.ContainsKey($key)) { return $manualDescriptions[$key] }
    return ''
}

function Get-KeywordDescription([string]$wiki, [string]$fallbackName) {
    $manual = Get-ManualDescription $fallbackName
    if ($manual) { return $manual }
    $title = Get-WikiTitle $wiki
    if ($title -and $wikiPages.ContainsKey($title)) {
        $d = Get-EffectDescription $wikiPages[$title]
        if ($d) { return $d }
    }
    $key = (Sanitize $fallbackName).ToLowerInvariant()
    if ($traitDescriptions.ContainsKey($key)) { return $traitDescriptions[$key] }
    return ''
}

# Second pass: search the wiki by name for entries whose metadata has no usable description.
$missingNames = @()
foreach ($s in $meta.skills) {
    if (-not (Get-KeywordDescription $s.wiki $s.name)) { $missingNames += [string]$s.name }
}
foreach ($e in $meta.equips) {
    if (-not (Get-KeywordDescription $e.wiki $e.name)) { $missingNames += [string]$e.name }
}
foreach ($a in $meta.ammunitions) {
    if (-not (Get-KeywordDescription $a.wiki $a.name)) { $missingNames += [string]$a.name }
}
foreach ($c in $chars.Values) {
    if (-not (Get-KeywordDescription $c.wiki $c.name)) { $missingNames += [string]$c.name }
}
foreach ($p in ($meta.weapons | ForEach-Object { $_.properties } | Where-Object { $_ } | Sort-Object -Unique)) {
    $pk = (Sanitize ([string]$p)).ToLowerInvariant()
    $has = $traitDescriptions.ContainsKey($pk)
    if (-not $has) {
        foreach ($tk in $traitDescriptions.Keys) {
            if ($pk.StartsWith($tk) -or $tk.StartsWith($pk)) { $has = $true; break }
        }
    }
    if (-not $has) { $missingNames += [string]$p }
}
$foundSearchTitles = @()
foreach ($name in ($missingNames | Sort-Object -Unique)) {
    $t = Find-WikiTitle $name
    if ($t -and -not $wikiPages.ContainsKey($t)) { $foundSearchTitles += $t }
}
if ($foundSearchTitles.Count -gt 0) {
    $extraPages = Fetch-WikiPages $foundSearchTitles
    foreach ($kv in $extraPages.GetEnumerator()) { $wikiPages[$kv.Key] = $kv.Value }
}

function Get-KeywordDescriptionWithSearch([string]$wiki, [string]$name) {
    $manual = Get-ManualDescription $name
    if ($manual) { return $manual }
    $d = Get-KeywordDescription $wiki $name
    if ($d) { return $d }
    $t = Find-WikiTitle $name
    if ($t -and $wikiPages.ContainsKey($t)) {
        $desc = Get-EffectDescription $wikiPages[$t]
        if ($desc) { return $desc }
    }
    if ($t -and $t -ne 'Traits') { return "See the Infinity Wiki: $t." }
    return 'See the Infinity rules for details.'
}

$skillLines = @()
foreach ($s in $meta.skills) {
    $desc = Get-KeywordDescriptionWithSearch $s.wiki $s.name
    $wiki = if ($s.wiki) { [string]$s.wiki } else { '' }
    $ru = Sanitize (Get-ExistingRu 'skills' ([string]$s.id))
    $skillLines += (@([string]$s.id, (Sanitize $s.name), (Sanitize $desc), (Sanitize $wiki), $ru) -join '|')
}
$equipLines = @()
foreach ($e in $meta.equips) {
    $desc = Get-KeywordDescriptionWithSearch $e.wiki $e.name
    $wiki = if ($e.wiki) { [string]$e.wiki } else { '' }
    $ru = Sanitize (Get-ExistingRu 'equips' ([string]$e.id))
    $equipLines += (@([string]$e.id, (Sanitize $e.name), (Sanitize $desc), (Sanitize $wiki), $ru) -join '|')
}
$ammoLines = @()
foreach ($a in $meta.ammunitions) {
    $desc = Get-KeywordDescriptionWithSearch $a.wiki $a.name
    $wiki = if ($a.wiki) { [string]$a.wiki } else { '' }
    $ru = Sanitize (Get-ExistingRu 'ammo' ([string]$a.id))
    $ammoLines += (@([string]$a.id, (Sanitize $a.name), (Sanitize $desc), (Sanitize $wiki), $ru) -join '|')
}
$charLines = @()
foreach ($id in ($chars.Keys | Sort-Object)) {
    $c = $chars[$id]
    $desc = Get-KeywordDescriptionWithSearch $c.wiki $c.name
    $wiki = if ($c.wiki) { [string]$c.wiki } else { '' }
    $ru = Sanitize (Get-ExistingRu 'chars' ([string]$id))
    $charLines += (@([string]$id, (Sanitize $c.name), (Sanitize $desc), (Sanitize $wiki), $ru) -join '|')
}

$allPropNames = @($meta.weapons | ForEach-Object { $_.properties } | Where-Object { $_ } | Sort-Object -Unique)
$propLines = @()
foreach ($p in $allPropNames) {
    $key = (Sanitize ([string]$p)).ToLowerInvariant()
    $desc = Get-ManualDescription ([string]$p)
    if (-not $desc) {
        if ($traitDescriptions.ContainsKey($key)) { $desc = $traitDescriptions[$key] }
        else {
            # Try a prefix match, e.g. "Disposable (2)" -> "disposable"
            foreach ($tk in $traitDescriptions.Keys) {
                if ($key.StartsWith($tk) -or $tk.StartsWith($key)) { $desc = $traitDescriptions[$tk]; break }
            }
        }
    }
    if (-not $desc) { $desc = Get-KeywordDescriptionWithSearch '' ([string]$p) }
    $propName = Sanitize ([string]$p)
    $ru = Sanitize (Get-ExistingRu 'weapon_props' $propName)
    $propLines += (@($propName, (Sanitize $desc), $ru) -join '|')
}

# ---------- Write catalog ----------
$sb = [System.Text.StringBuilder]::new()
$version = if ($versions.Count -gt 0) { $versions.Values | Sort-Object | Select-Object -Last 1 } else { '' }
[void]$sb.AppendLine("# version=$version")

[void]$sb.AppendLine('[types]')
foreach ($id in ($types.Keys | Sort-Object)) { [void]$sb.AppendLine("$id|$(Sanitize $types[$id])") }
[void]$sb.AppendLine('[categories]')
foreach ($id in ($categories.Keys | Sort-Object)) { [void]$sb.AppendLine("$id|$(Sanitize $categories[$id])") }
[void]$sb.AppendLine('[chars]'); $charLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[skills]'); $skillLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[equips]'); $equipLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[ammo]'); $ammoLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[weapon_props]'); $propLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[weapons]'); $weaponLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[fireteam_limits]'); $fireteamLimitLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[fireteam_tables]'); $fireteamTableLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[unit_skill_extras]'); $unitSkillExtraLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[unit_weapon_extras]'); $unitWeaponExtraLines | ForEach-Object { [void]$sb.AppendLine($_) }
[void]$sb.AppendLine('[units]')
foreach ($key in ($units.Keys | Sort-Object)) { [void]$sb.AppendLine("$key|$($units[$key])") }

$outDir = Split-Path -Parent $OutPath
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
[System.IO.File]::WriteAllText($OutPath, $sb.ToString(), [System.Text.UTF8Encoding]::new($false))
[System.IO.File]::WriteAllText($VersionPath, "$version`n", [System.Text.UTF8Encoding]::new($false))

$emptyDescriptions = @($skillLines + $equipLines + $ammoLines + $charLines | Where-Object { ($_ -split '\|')[2] -eq '' }).Count
$emptyPropDescriptions = @($propLines | Where-Object { ($_ -split '\|')[1] -eq '' }).Count
Write-Host "Wrote catalog: $($units.Count) units, $($weaponLines.Count) weapons, version=$version"
Write-Host "Keywords without description: skills/equips/ammo/chars=$emptyDescriptions, weapon props=$emptyPropDescriptions"

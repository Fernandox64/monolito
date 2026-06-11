param(
  [string]$OutputPath          = "docs\stats_tmp.json",
  [string]$StopFile            = "",
  [string]$ContainerFilter     = "",
  [int]$MaxDurationSeconds     = 600,
  [int]$IntervalSeconds        = 2
)

$ErrorActionPreference = "SilentlyContinue"

function ConvertTo-MB {
  param([string]$s)
  $s = $s.Trim()
  if ($s -match '([\d.]+)\s*GiB') { return [double]$Matches[1] * 1024.0 }
  if ($s -match '([\d.]+)\s*MiB') { return [double]$Matches[1] }
  if ($s -match '([\d.]+)\s*GB')  { return [double]$Matches[1] * 1024.0 }
  if ($s -match '([\d.]+)\s*MB')  { return [double]$Matches[1] }
  if ($s -match '([\d.]+)\s*kB')  { return [double]$Matches[1] / 1024.0 }
  if ($s -match '([\d.]+)\s*KiB') { return [double]$Matches[1] / 1024.0 }
  if ($s -match '([\d.]+)\s*B\b') { return [double]$Matches[1] / (1024.0 * 1024.0) }
  return 0.0
}

$ticks    = [System.Collections.Generic.List[PSCustomObject]]::new()
$deadline = (Get-Date).AddSeconds($MaxDurationSeconds)

while ((Get-Date) -lt $deadline) {
  if ($StopFile -and (Test-Path -LiteralPath $StopFile)) { break }

  try {
    $lines   = docker stats --no-stream --format "{{json .}}" 2>$null
    $tickCpu = 0.0
    $tickMem = 0.0
    $matched = 0

    foreach ($line in $lines) {
      if ([string]::IsNullOrWhiteSpace($line)) { continue }
      try {
        $obj = $line | ConvertFrom-Json
        if ($ContainerFilter) {
          $filters = $ContainerFilter -split ',' | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne '' }
          $hit = $false
          foreach ($f in $filters) { if ($obj.Name -like "*$f*") { $hit = $true; break } }
          if (-not $hit) { continue }
        }
        $cpu    = [double]($obj.CPUPerc -replace '[%\s]', '')
        $memStr = ($obj.MemUsage -split ' / ')[0]
        $memMB  = ConvertTo-MB $memStr
        $tickCpu += $cpu
        $tickMem += $memMB
        $matched++
      } catch {}
    }

    if ($matched -gt 0) {
      $ticks.Add([PSCustomObject]@{
        ts      = (Get-Date).ToString("HH:mm:ss")
        cpu_pct = [Math]::Round($tickCpu, 2)
        mem_mb  = [Math]::Round($tickMem, 1)
      })
    }
  } catch {}

  Start-Sleep -Seconds $IntervalSeconds
}

if ($ticks.Count -eq 0) {
  $result = [PSCustomObject]@{
    sample_count = 0
    avg_cpu_pct  = 0
    max_cpu_pct  = 0
    avg_mem_mb   = 0
    max_mem_mb   = 0
    filter       = $ContainerFilter
    samples      = @()
  }
} else {
  $cpuVals = @($ticks | ForEach-Object { $_.cpu_pct })
  $memVals = @($ticks | ForEach-Object { $_.mem_mb })
  $result  = [PSCustomObject]@{
    sample_count = $ticks.Count
    avg_cpu_pct  = [Math]::Round(($cpuVals | Measure-Object -Average).Average, 1)
    max_cpu_pct  = [Math]::Round(($cpuVals | Measure-Object -Maximum).Maximum, 1)
    avg_mem_mb   = [Math]::Round(($memVals | Measure-Object -Average).Average, 1)
    max_mem_mb   = [Math]::Round(($memVals | Measure-Object -Maximum).Maximum, 1)
    filter       = $ContainerFilter
    samples      = $ticks
  }
}

$dir = Split-Path -Parent $OutputPath
if ($dir -and (-not (Test-Path $dir))) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
$result | ConvertTo-Json -Depth 10 | Set-Content -Path $OutputPath -Encoding UTF8

Write-Host "[stats] $($result.sample_count) amostras | filter='$ContainerFilter' | cpu_avg=$($result.avg_cpu_pct)% cpu_max=$($result.max_cpu_pct)% | mem_avg=$($result.avg_mem_mb) MB mem_max=$($result.max_mem_mb) MB"

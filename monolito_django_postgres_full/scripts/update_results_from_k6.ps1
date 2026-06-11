param(
  [Parameter(Mandatory = $true)]
  [string]$MonolithSummaryPath,

  [Parameter(Mandatory = $true)]
  [string]$MicroSummaryPath,

  [string]$MonolithStatsPath        = "",
  [string]$MicroStatsPath           = "",
  [string]$MicroBusinessStatsPath   = "",

  [string]$SnapshotPath        = "app/app/data/results_snapshot.json",
  [string]$ScenarioLabel       = "C2",
  [int]$Vus                    = 0,
  [int]$DurationSeconds        = 0
)

$ErrorActionPreference = "Stop"

function Read-JsonFile {
  param([string]$Path)
  if (-not (Test-Path -LiteralPath $Path)) {
    throw "Arquivo nao encontrado: $Path"
  }
  return Get-Content -LiteralPath $Path -Raw | ConvertFrom-Json
}

function Round2 {
  param([double]$Value)
  return [Math]::Round($Value, 2)
}

function Get-K6Stat {
  param($Summary)

  # k6 --summary-export atual: metricas ficam direto no objeto, sem sub-objeto .values
  $duration  = $Summary.metrics.http_req_duration
  $reqs      = $Summary.metrics.http_reqs
  $failed    = $Summary.metrics.http_req_failed
  $checks    = $Summary.metrics.checks
  $data      = $Summary.metrics.data_received

  $p95         = [double]$duration.'p(95)'
  $avg         = [double]$duration.avg
  $reqCount    = [double]$reqs.count
  $reqRate     = [double]$reqs.rate
  $failedRate  = [double]$failed.value   # 0-1: taxa de falha
  $checksRate  = [double]$checks.value   # 0-1: taxa de checks ok
  $dataKb      = ([double]$data.count) / 1024.0

  return [PSCustomObject]@{
    ReqCount           = [int][Math]::Round($reqCount, 0)
    ReqRate            = Round2 $reqRate
    AvgMs              = Round2 $avg
    P95Ms              = Round2 $p95
    FailedPct          = Round2 ($failedRate * 100.0)
    ChecksPct          = Round2 ($checksRate * 100.0)
    DataReceivedKb     = Round2 $dataKb
    ValidRun           = ($reqCount -gt 0)
    ThresholdP95Pass   = ($p95 -lt 800.0)
    ThresholdFailedPass = ($failedRate -lt 0.01)
  }
}

function Get-DockerStats {
  param([string]$Path)
  if (-not $Path -or -not (Test-Path -LiteralPath $Path)) { return $null }
  $data = Get-Content -LiteralPath $Path -Raw | ConvertFrom-Json
  if ($null -eq $data -or $data.sample_count -eq 0) { return $null }
  return $data
}

function Find-Table {
  param($Snapshot, [string]$TitlePrefix)
  return $Snapshot.tables | Where-Object { $_.title -like "$TitlePrefix*" } | Select-Object -First 1
}

function Find-Row {
  param($Table, [string]$Metric)
  return $Table.rows | Where-Object { $_.metric -eq $Metric } | Select-Object -First 1
}

function Set-RowValue {
  param($Table, [string]$Metric, [string]$ArchitectureField, $Value)
  $row = Find-Row -Table $Table -Metric $Metric
  if ($null -ne $row) {
    $row.$ArchitectureField = $Value
  }
}

function Set-SummaryValue {
  param($Snapshot, [string]$LabelPrefix, [string]$ArchitectureField, [string]$Value)
  $card = $Snapshot.summary | Where-Object { $_.label -like "$LabelPrefix*" } | Select-Object -First 1
  if ($null -ne $card) {
    $card.$ArchitectureField = $Value
  }
}

function Add-RunRecord {
  param(
    $Snapshot,
    [string]$Architecture,
    [string]$Scenario,
    [string]$SummaryPath,
    [bool]$IsPass
  )

  $now = Get-Date
  $id  = "run-k6-$($Scenario.ToLower())-$Architecture-" + $now.ToString("yyyyMMddHHmmss")

  $run = [PSCustomObject]@{
    id           = $id
    architecture = $Architecture
    type         = "load"
    timestamp    = $now.ToString("yyyy-MM-ddTHH:mm:sszzz")
    source       = "k6 summary import (scenario $Scenario)"
    status       = $(if ($IsPass) { "PASS" } else { "FAIL" })
    artifacts    = @($SummaryPath, "loadtest_k6.js")
  }

  $existing       = @($Snapshot.runs)
  $Snapshot.runs  = @($run) + $existing
}

function Update-Architecture {
  param(
    $Snapshot,
    [string]$Architecture,
    $Stats,
    $DockerStats,
    $BusinessDockerStats,
    [string]$Scenario,
    [int]$InputVus,
    [int]$InputDuration,
    [string]$SummaryPath
  )

  $field = if ($Architecture -eq "monolith") { "monolith" } else { "microservices" }

  $tableLoad = Find-Table -Snapshot $Snapshot -TitlePrefix "2) Carga HTTP"
  if ($null -eq $tableLoad) {
    throw "Tabela de carga HTTP nao encontrada no snapshot."
  }
  $tableLoad.title = "2) Carga HTTP - Cenario $Scenario (k6)"

  # Metricas de carga HTTP (k6)
  if ($InputVus -gt 0)      { Set-RowValue -Table $tableLoad -Metric "Usuarios virtuais (VUs)"           -ArchitectureField $field -Value $InputVus }
  if ($InputDuration -gt 0) { Set-RowValue -Table $tableLoad -Metric "Duracao do teste"                  -ArchitectureField $field -Value $InputDuration }
  Set-RowValue -Table $tableLoad -Metric "Requisicoes totais"                -ArchitectureField $field -Value $Stats.ReqCount
  Set-RowValue -Table $tableLoad -Metric "Throughput"                        -ArchitectureField $field -Value $Stats.ReqRate
  Set-RowValue -Table $tableLoad -Metric "Latencia media"                    -ArchitectureField $field -Value $Stats.AvgMs
  Set-RowValue -Table $tableLoad -Metric "Latencia p95"                      -ArchitectureField $field -Value $Stats.P95Ms
  Set-RowValue -Table $tableLoad -Metric "Taxa de erro HTTP"                 -ArchitectureField $field -Value $Stats.FailedPct
  Set-RowValue -Table $tableLoad -Metric "Checks funcionais bem-sucedidos"   -ArchitectureField $field -Value $Stats.ChecksPct
  Set-RowValue -Table $tableLoad -Metric "Dados recebidos totais"            -ArchitectureField $field -Value $Stats.DataReceivedKb

  # Metricas de recursos Docker (CPU / RAM) - todos os containers
  if ($null -ne $DockerStats) {
    Set-RowValue -Table $tableLoad -Metric "CPU media (todos containers)"    -ArchitectureField $field -Value $DockerStats.avg_cpu_pct
    Set-RowValue -Table $tableLoad -Metric "CPU maxima (todos containers)"   -ArchitectureField $field -Value $DockerStats.max_cpu_pct
    Set-RowValue -Table $tableLoad -Metric "RAM media (todos containers)"    -ArchitectureField $field -Value $DockerStats.avg_mem_mb
    Set-RowValue -Table $tableLoad -Metric "RAM maxima (todos containers)"   -ArchitectureField $field -Value $DockerStats.max_mem_mb

    Set-SummaryValue -Snapshot $Snapshot -LabelPrefix "CPU Media"  -ArchitectureField $field -Value ("{0}%" -f $DockerStats.avg_cpu_pct)
    Set-SummaryValue -Snapshot $Snapshot -LabelPrefix "RAM Media"  -ArchitectureField $field -Value ("{0} MB" -f $DockerStats.avg_mem_mb)
  }

  # Metricas de recursos Docker (CPU / RAM) - apenas servicos de negocio
  if ($null -ne $BusinessDockerStats) {
    Set-RowValue -Table $tableLoad -Metric "CPU media (servicos negocio)"  -ArchitectureField $field -Value $BusinessDockerStats.avg_cpu_pct
    Set-RowValue -Table $tableLoad -Metric "CPU maxima (servicos negocio)" -ArchitectureField $field -Value $BusinessDockerStats.max_cpu_pct
    Set-RowValue -Table $tableLoad -Metric "RAM media (servicos negocio)"  -ArchitectureField $field -Value $BusinessDockerStats.avg_mem_mb
    Set-RowValue -Table $tableLoad -Metric "RAM maxima (servicos negocio)" -ArchitectureField $field -Value $BusinessDockerStats.max_mem_mb
  }

  # Cards de resumo (k6)
  Set-SummaryValue -Snapshot $Snapshot -LabelPrefix "Latencia p95"     -ArchitectureField $field -Value ("{0} ms" -f $Stats.P95Ms)
  Set-SummaryValue -Snapshot $Snapshot -LabelPrefix "Throughput"       -ArchitectureField $field -Value ("{0} req/s" -f $Stats.ReqRate)
  Set-SummaryValue -Snapshot $Snapshot -LabelPrefix "Taxa de Erro HTTP" -ArchitectureField $field -Value ("{0}%" -f $Stats.FailedPct)

  # Tabela de confiabilidade
  $tableReliability = Find-Table -Snapshot $Snapshot -TitlePrefix "3) Confiabilidade"
  if ($null -ne $tableReliability) {
    Set-RowValue -Table $tableReliability -Metric "Threshold p95 < 800ms"            -ArchitectureField $field -Value $(if ($Stats.ThresholdP95Pass)   { "PASS" } else { "FAIL" })
    Set-RowValue -Table $tableReliability -Metric "Threshold http_req_failed < 1%"   -ArchitectureField $field -Value $(if ($Stats.ThresholdFailedPass) { "PASS" } else { "FAIL" })
    Set-RowValue -Table $tableReliability -Metric "Execucao valida (http_reqs > 0)"  -ArchitectureField $field -Value $(if ($Stats.ValidRun)            { "PASS" } else { "FAIL" })
  }

  Add-RunRecord -Snapshot $Snapshot -Architecture $Architecture -Scenario $Scenario -SummaryPath $SummaryPath -IsPass ($Stats.ValidRun)
}

# --- Execucao principal ---

$snapshot       = Read-JsonFile -Path $SnapshotPath
$monoSummary    = Read-JsonFile -Path $MonolithSummaryPath
$microSummary   = Read-JsonFile -Path $MicroSummaryPath

$monoStats      = Get-K6Stat -Summary $monoSummary
$microStats     = Get-K6Stat -Summary $microSummary

$monoDockerStats      = Get-DockerStats -Path $MonolithStatsPath
$microDockerStats     = Get-DockerStats -Path $MicroStatsPath
$microBizDockerStats  = Get-DockerStats -Path $MicroBusinessStatsPath

Update-Architecture -Snapshot $snapshot -Architecture "monolith"     -Stats $monoStats  -DockerStats $monoDockerStats  -BusinessDockerStats $null               -Scenario $ScenarioLabel -InputVus $Vus -InputDuration $DurationSeconds -SummaryPath $MonolithSummaryPath
Update-Architecture -Snapshot $snapshot -Architecture "microservices" -Stats $microStats -DockerStats $microDockerStats -BusinessDockerStats $microBizDockerStats -Scenario $ScenarioLabel -InputVus $Vus -InputDuration $DurationSeconds -SummaryPath $MicroSummaryPath

$snapshot.updated_at = (Get-Date).ToString("yyyy-MM-ddTHH:mm:sszzz")

$notes      = @($snapshot.notes)
$importNote = "Import automatico k6 concluido para cenario $ScenarioLabel."
if ($notes -notcontains $importNote) {
  $snapshot.notes = @($importNote) + $notes
}

$jsonOut = $snapshot | ConvertTo-Json -Depth 100
[System.IO.File]::WriteAllText($SnapshotPath, $jsonOut, [System.Text.UTF8Encoding]::new($false))

Write-Host ""
Write-Host "=== Snapshot atualizado: $SnapshotPath ==="
Write-Host "Monolito     -> p95=$($monoStats.P95Ms)ms  req/s=$($monoStats.ReqRate)  erro=$($monoStats.FailedPct)%"
if ($monoDockerStats)  { Write-Host "               cpu_avg=$($monoDockerStats.avg_cpu_pct)%  cpu_max=$($monoDockerStats.max_cpu_pct)%  ram_avg=$($monoDockerStats.avg_mem_mb)MB  ram_max=$($monoDockerStats.max_mem_mb)MB" }
Write-Host "Microservicos -> p95=$($microStats.P95Ms)ms  req/s=$($microStats.ReqRate)  erro=$($microStats.FailedPct)%"
if ($microDockerStats) { Write-Host "               cpu_avg=$($microDockerStats.avg_cpu_pct)%  cpu_max=$($microDockerStats.max_cpu_pct)%  ram_avg=$($microDockerStats.avg_mem_mb)MB  ram_max=$($microDockerStats.max_mem_mb)MB" }

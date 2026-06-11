param(
  [string]$Scenario           = "C2",
  [int]   $Vus                = 10,
  [string]$Duration           = "60s",
  [int]   $DurationSeconds    = 60,
  [string]$MonoFilter         = "monolito",
  [string]$MicroFilter        = "microservices",
  [string]$MicroBizFilter     = "catalog-service,order-service,api-gateway,catalog-db,order-db",
  [int]   $StatsInterval      = 2
)

$ErrorActionPreference = "Stop"
$root        = $PSScriptRoot
$StatsScript = "$root\scripts\collect_docker_stats.ps1"
$UpdateScript= "$root\scripts\update_results_from_k6.ps1"
$K6Script    = "$root\loadtest_k6.js"

$MonoSummary  = "$root\docs\k6_monolith_$Scenario.json"
$MicroSummary = "$root\docs\k6_micro_$Scenario.json"
$MonoStats    = "$root\docs\stats_monolith_$Scenario.json"
$MicroStats   = "$root\docs\stats_micro_$Scenario.json"
$MicroBizStats= "$root\docs\stats_micro_biz_$Scenario.json"
$StopMono     = "$root\docs\.stop_stats_mono"
$StopMicro    = "$root\docs\.stop_stats_micro"
$StopMicroBiz = "$root\docs\.stop_stats_micro_biz"

if (-not (Test-Path "$root\docs")) { New-Item -ItemType Directory "$root\docs" | Out-Null }

Write-Host ""
Write-Host "============================================================"
Write-Host "  TESTES DE COMPARACAO COM CPU/RAM"
Write-Host "  Cenario : $Scenario   VUs: $Vus   Duracao: $Duration"
Write-Host "  Monolito  -> http://localhost:8000   filtro: $MonoFilter"
Write-Host "  Micro     -> http://localhost:9000   filtro: $MicroFilter"
Write-Host "============================================================"

function Start-StatsJob {
  param([string]$Out, [string]$Stop, [string]$Filter, [string]$Label)

  if (Test-Path $Stop) { Remove-Item $Stop -Force }

  Write-Host "  [stats] Iniciando coleta $Label..."
  $job = Start-Job -ScriptBlock {
    param($script, $out, $stop, $filter, $interval)
    & $script -OutputPath $out -StopFile $stop `
              -ContainerFilter $filter `
              -IntervalSeconds $interval `
              -MaxDurationSeconds 600
  } -ArgumentList $StatsScript, $Out, $Stop, $Filter, $StatsInterval

  return $job
}

function Stop-StatsJob {
  param($Job, [string]$Stop, [string]$Label)

  "stop" | Set-Content $Stop -Encoding UTF8
  Write-Host "  [stats] Aguardando finalizacao $Label (max 15s)..."
  $null = Wait-Job $Job -Timeout 15
  $output = Receive-Job $Job 2>&1
  Remove-Job $Job -Force
  if ($output) { Write-Host "  [stats] $output" }
}

# -------------------------------------------------------
# MONOLITO
# -------------------------------------------------------
Write-Host ""
Write-Host "[1/5] Coletando CPU/RAM do MONOLITO em background..."
$monoJob = Start-StatsJob -Out $MonoStats -Stop $StopMono -Filter $MonoFilter -Label "monolito"
Start-Sleep -Seconds 2

Write-Host "[2/5] k6 -> MONOLITO (http://localhost:8000)..."
& k6 run $K6Script `
    -e TARGET=monolith `
    -e VUS=$Vus `
    -e DURATION=$Duration `
    --summary-export $MonoSummary
$monoExit = $LASTEXITCODE
Write-Host "  k6 monolito finalizado (exit $monoExit$(if ($monoExit -ne 0) { ' - threshold falhou, dados gravados mesmo assim' }))"

Stop-StatsJob -Job $monoJob -Stop $StopMono -Label "monolito"

# -------------------------------------------------------
# MICROSERVICOS
# -------------------------------------------------------
Write-Host ""
Write-Host "[3/5] Coletando CPU/RAM dos MICROSERVICOS em background (todos + negocio)..."
$microJob    = Start-StatsJob -Out $MicroStats    -Stop $StopMicro    -Filter $MicroFilter    -Label "microservicos (todos)"
$microBizJob = Start-StatsJob -Out $MicroBizStats -Stop $StopMicroBiz -Filter $MicroBizFilter -Label "microservicos (negocio)"
Start-Sleep -Seconds 2

Write-Host "[4/5] k6 -> MICROSERVICOS (http://localhost:9000)..."
& k6 run $K6Script `
    -e TARGET=micro `
    -e VUS=$Vus `
    -e DURATION=$Duration `
    --summary-export $MicroSummary
$microExit = $LASTEXITCODE
Write-Host "  k6 micro finalizado (exit $microExit$(if ($microExit -ne 0) { ' - threshold falhou, dados gravados mesmo assim' }))"

Stop-StatsJob -Job $microJob    -Stop $StopMicro    -Label "microservicos (todos)"
Stop-StatsJob -Job $microBizJob -Stop $StopMicroBiz -Label "microservicos (negocio)"

# -------------------------------------------------------
# ATUALIZAR SNAPSHOT
# -------------------------------------------------------
Write-Host ""
Write-Host "[5/5] Atualizando snapshot de resultados..."
& $UpdateScript `
    -MonolithSummaryPath      $MonoSummary    `
    -MicroSummaryPath         $MicroSummary   `
    -MonolithStatsPath        $MonoStats      `
    -MicroStatsPath           $MicroStats     `
    -MicroBusinessStatsPath   $MicroBizStats  `
    -ScenarioLabel            $Scenario       `
    -Vus                      $Vus            `
    -DurationSeconds          $DurationSeconds

Write-Host ""
Write-Host "============================================================"
Write-Host "  CONCLUIDO"
Write-Host "  Monolito exit : $monoExit"
Write-Host "  Micro    exit : $microExit"
Write-Host "  Resultados    : http://localhost:8000/results/"
Write-Host "============================================================"
Start-Process "http://localhost:8000/results/"

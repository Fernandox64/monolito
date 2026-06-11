@echo off
setlocal

cd /d "%~dp0"

if not exist ".\scripts\update_results_from_k6.ps1" (
  echo [ERRO] Nao encontrei .\scripts\update_results_from_k6.ps1
  echo Abra este .bat na raiz do projeto monolito_django_postgres_full.
  pause
  exit /b 1
)

if not exist ".\docs" mkdir ".\docs"

where k6 >nul 2>&1
if errorlevel 1 (
  echo [ERRO] k6 nao encontrado no PATH.
  echo Instale o k6 e tente novamente.
  pause
  exit /b 1
)

set "SCENARIO=C2"
set "VUS=10"
set "DURATION=60s"
set "DURATION_SECONDS=60"

set "MONO_SUMMARY=.\docs\k6_monolith_%SCENARIO%.json"
set "MICRO_SUMMARY=.\docs\k6_micro_%SCENARIO%.json"

echo.
echo [1/4] Rodando k6 no MONOLITO (http://localhost:8000)...
k6 run .\loadtest_k6.js -e TARGET=monolith -e VUS=%VUS% -e DURATION=%DURATION% --summary-export "%MONO_SUMMARY%"
if errorlevel 1 goto :fail

echo.
echo [2/4] Rodando k6 no MICROSERVICOS (http://localhost:9000)...
k6 run .\loadtest_k6.js -e TARGET=micro -e VUS=%VUS% -e DURATION=%DURATION% --summary-export "%MICRO_SUMMARY%"
if errorlevel 1 goto :fail

echo.
echo [3/4] Atualizando snapshot da pagina /results ...
powershell -NoProfile -ExecutionPolicy Bypass -File ".\scripts\update_results_from_k6.ps1" -MonolithSummaryPath "%MONO_SUMMARY%" -MicroSummaryPath "%MICRO_SUMMARY%" -ScenarioLabel "%SCENARIO%" -Vus %VUS% -DurationSeconds %DURATION_SECONDS%
if errorlevel 1 goto :fail

echo.
echo [4/4] Concluido com sucesso.
echo Abra: http://localhost:8000/results/
start "" "http://localhost:8000/results/"

echo.
pause
exit /b 0

:fail
echo.
echo [FALHA] O processo foi interrompido por erro.
echo Verifique se monolito (8000) e microservicos (9000) estao em execucao.
pause
exit /b 1

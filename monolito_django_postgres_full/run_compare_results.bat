@echo off
cd /d "%~dp0"
powershell -ExecutionPolicy Bypass -File .\run_tests.ps1
pause

@echo off
chcp 65001 >nul
cd /d "%~dp0"
docker compose stop
echo.
echo   Sistema desligado. Os dados de demonstracao continuam salvos.
echo   Para apagar tudo e recomecar do zero use:  docker compose down -v
pause

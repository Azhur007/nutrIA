@echo off
chcp 65001 >nul
title nutria - iniciando
cd /d "%~dp0"
echo.
echo   nutria. - Sistema Virtual Inteligente de Orientacao Nutricional
echo   ----------------------------------------------------------------
echo.
where docker >nul 2>nul
if errorlevel 1 (
  echo   O Docker Desktop nao foi encontrado.
  echo   Instale gratuitamente em https://www.docker.com/products/docker-desktop/
  echo   e depois de abrir o Docker Desktop, execute este arquivo de novo.
  start "" "https://www.docker.com/products/docker-desktop/"
  pause
  exit /b 1
)
docker info >nul 2>nul
if errorlevel 1 (
  echo   O Docker Desktop esta instalado, mas nao esta aberto.
  echo   Abra o Docker Desktop, espere aparecer "Engine running" e execute este arquivo de novo.
  pause
  exit /b 1
)
powershell -NoProfile -ExecutionPolicy Bypass -File "scripts\iniciar\gerar-env.ps1"
if errorlevel 1 ( pause & exit /b 1 )
echo   Montando e iniciando o sistema. Na primeira vez leva de 5 a 15 minutos...
echo   IMPORTANTE: nao clique dentro desta janela. Clicar pausa o processo.
echo   Se parar de andar, aperte Esc ou Enter nesta janela.
echo.
docker compose up -d --build
if errorlevel 1 (
  echo.
  echo   Algo deu errado ao iniciar. Veja as mensagens acima.
  pause
  exit /b 1
)
echo.
echo   Aguardando o sistema ficar pronto...
powershell -NoProfile -Command "for($i=0;$i -lt 90;$i++){try{$null=Invoke-WebRequest -UseBasicParsing 'http://127.0.0.1:3000/login' -TimeoutSec 3; exit 0}catch{if($_.Exception.Response){exit 0}}; Start-Sleep -Seconds 2}; exit 1"
if errorlevel 1 (
  echo   O sistema demorou mais que o esperado. Veja os registros com:  docker compose logs
  pause
  exit /b 1
)
start "" "http://localhost:3000/login"
echo.
echo   Pronto! O navegador vai abrir em http://localhost:3000
echo.
echo   Nutricionista:  ana.silva@nutria.com.br   (entrar em /login)
echo   Paciente:       mariana@email.com         (entrar em /entrar)
echo   Senha de todos: Nutria@2026
echo.
echo   Para desligar, de duplo clique em PARAR-NUTRIA.bat
echo.
pause

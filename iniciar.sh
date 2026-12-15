#!/bin/sh
# Inicia o nutria no macOS ou Linux (requer Docker). Uso: ./iniciar.sh
set -eu
cd "$(dirname "$0")"
command -v docker >/dev/null 2>&1 || { echo "Instale o Docker: https://www.docker.com/products/docker-desktop/"; exit 1; }
docker info >/dev/null 2>&1 || { echo "Abra o Docker e execute de novo."; exit 1; }
sh scripts/iniciar/gerar-env.sh
echo "Montando e iniciando o sistema (na primeira vez leva de 5 a 15 minutos)..."
docker compose up -d --build
echo "Aguardando o sistema ficar pronto..."
i=0
until curl -s -o /dev/null http://127.0.0.1:3000/login; do
  i=$((i+1)); [ "$i" -gt 150 ] && { echo "Demorou mais que o esperado. Veja: docker compose logs"; exit 1; }
  sleep 2
done
url=http://localhost:3000/login
(command -v open >/dev/null && open "$url") || (command -v xdg-open >/dev/null && xdg-open "$url") || true
echo "Pronto: $url"
echo "Nutricionista: ana.silva@nutria.com.br | Paciente: mariana@email.com | Senha: Nutria@2026"
echo "Para desligar: docker compose stop"

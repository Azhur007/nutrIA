#!/bin/sh
# Cria o arquivo .env da demonstração a partir do .env.example, com senhas aleatórias.
set -eu
raiz="$(cd "$(dirname "$0")/../.." && pwd)"
[ -f "$raiz/.env" ] && exit 0
aleatorio() { od -An -N"$1" -tx1 /dev/urandom | tr -d ' \n'; }
umask 077
while IFS= read -r linha || [ -n "$linha" ]; do
  case "$linha" in
    POSTGRES_PASSWORD=*|DB_MIGRATOR_PASSWORD=*|DB_APP_PASSWORD=*) echo "${linha%%=*}=$(aleatorio 24)" ;;
    IA_CHAVE=*) echo "IA_CHAVE=$(aleatorio 32)" ;;
    *) echo "$linha" ;;
  esac
done < "$raiz/.env.example" > "$raiz/.env"
echo "Arquivo .env criado com senhas aleatórias."

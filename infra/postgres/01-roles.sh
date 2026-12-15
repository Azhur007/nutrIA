#!/bin/sh
# Cria os papéis do banco com privilégio mínimo:
#  - nutria_migrator: dono do esquema, usado só pelo Flyway para criar tabelas, views e procedures;
#  - nutria_app: usado pela API, pode consultar, inserir e atualizar, mas não pode apagar linhas
#    (o sistema usa exclusão lógica) nem alterar a estrutura do banco.
set -eu

psql -v ON_ERROR_STOP=1 \
     -v migrator_senha="$NUTRIA_MIGRATOR_PASSWORD" \
     -v app_senha="$NUTRIA_APP_PASSWORD" \
     -v banco="$POSTGRES_DB" \
     --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<'EOSQL'
create role nutria_migrator login password :'migrator_senha';
create role nutria_app login password :'app_senha';

revoke all on database :"banco" from public;
grant connect on database :"banco" to nutria_migrator, nutria_app;

revoke create on schema public from public;
alter schema public owner to nutria_migrator;
grant usage on schema public to nutria_app;

alter default privileges for role nutria_migrator in schema public
    grant select, insert, update on tables to nutria_app;
alter default privileges for role nutria_migrator in schema public
    grant usage, select on sequences to nutria_app;
alter default privileges for role nutria_migrator in schema public
    revoke execute on routines from public;
alter default privileges for role nutria_migrator in schema public
    grant execute on routines to nutria_app;
EOSQL

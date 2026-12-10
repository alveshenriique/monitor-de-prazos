#!/bin/sh
# Cria um banco e um usuário dono para cada serviço.
# Roda apenas na primeira inicialização do volume do Postgres.
set -eu

cria_banco() {
    psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
        -v nome="$1" -v usuario="$2" -v senha="$3" <<'SQL'
CREATE ROLE :"usuario" LOGIN PASSWORD :'senha';
CREATE DATABASE :"nome" OWNER :"usuario";
REVOKE ALL ON DATABASE :"nome" FROM PUBLIC;
SQL
}

cria_banco "$PRAZOS_DB_NAME" "$PRAZOS_DB_USER" "$PRAZOS_DB_PASSWORD"
cria_banco "$NOTIFICACAO_DB_NAME" "$NOTIFICACAO_DB_USER" "$NOTIFICACAO_DB_PASSWORD"

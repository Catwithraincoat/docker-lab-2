#!/bin/sh
set -eu

if [ ! -s "$POSTGRES_PASSWORD_FILE" ]; then
    if [ -f "$PGDATA/PG_VERSION" ]; then
        echo 'Для существующей базы восстановите том db-secret с исходным паролем.' >&2
        exit 1
    fi
    (umask 077 && hexdump -v -n 32 -e '1/1 "%02x"' /dev/urandom > "$POSTGRES_PASSWORD_FILE")
    chown 10001:10001 "$POSTGRES_PASSWORD_FILE"
fi

exec docker-entrypoint.sh postgres

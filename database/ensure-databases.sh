#!/bin/sh
# Health check for the VentureSeed PostgreSQL container.
#
# Succeeds only when the server accepts connections and every database listed in
# create-databases.sql exists. Missing databases are created, so a volume whose
# first-start init never created them (for example from an earlier deployment)
# is repaired on the next start instead of making the services crash.
#
# Runs inside the container over the local socket, which the official image
# trusts for local connections, so no password is needed.
set -eu

SQL_FILE=/usr/local/share/ventureseed/create-databases.sql

pg_isready -q -U "$POSTGRES_USER" -d postgres

for db in $(sed -n 's/^CREATE DATABASE \([A-Za-z0-9_]*\);.*$/\1/p' "$SQL_FILE"); do
    exists=$(psql -U "$POSTGRES_USER" -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '$db'")
    if [ "$exists" != "1" ]; then
        psql -q -U "$POSTGRES_USER" -d postgres -c "CREATE DATABASE \"$db\""
        echo "created database $db"
    fi
done

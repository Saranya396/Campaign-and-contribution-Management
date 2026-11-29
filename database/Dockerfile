# PostgreSQL with the VentureSeed databases created on first start of an empty volume.
FROM postgres:16-alpine
COPY create-databases.sql /docker-entrypoint-initdb.d/01-create-databases.sql

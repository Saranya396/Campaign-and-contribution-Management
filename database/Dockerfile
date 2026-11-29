# PostgreSQL for VentureSeed. The container health check (ensure-databases.sh)
# creates any database from create-databases.sql that does not exist yet, on new
# and existing volumes alike, and reports healthy only once all of them exist.
FROM postgres:16-alpine
COPY create-databases.sql /usr/local/share/ventureseed/create-databases.sql
COPY ensure-databases.sh /usr/local/bin/ensure-databases.sh
RUN chmod 0755 /usr/local/bin/ensure-databases.sh

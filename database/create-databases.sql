-- Run while connected to PostgreSQL as an administrator (port 5433 configured in the app properties).
-- Under Docker Compose, database/ensure-databases.sh creates any of these that are missing (see database/Dockerfile).
CREATE DATABASE ventureseed_auth;
CREATE DATABASE ventureseed_campaign;
CREATE DATABASE ventureseed_contribution;
CREATE DATABASE ventureseed_payment;

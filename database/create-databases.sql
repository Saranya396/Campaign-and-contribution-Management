-- Run while connected to PostgreSQL as an administrator (port 5433 configured in the app properties).
-- Docker Compose runs this automatically on the first start of an empty volume (see database/Dockerfile).
CREATE DATABASE ventureseed_auth;
CREATE DATABASE ventureseed_campaign;
CREATE DATABASE ventureseed_contribution;
CREATE DATABASE ventureseed_payment;

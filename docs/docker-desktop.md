# Run VentureSeed with Docker Compose

The Compose stack runs PostgreSQL, Eureka, the four business services and the API Gateway. It works the same on Docker Desktop (macOS/Windows) and on a Linux server with Docker Engine and the Compose plugin.

## 1. Configure

In the repository root, copy `.env.example` to `.env` and change every secret:

    cp .env.example .env

- `POSTGRES_PASSWORD`, `ADMIN_PASSWORD`: strong, unique passwords.
- `JWT_SECRET`: a random value of at least 32 characters, for example the output of `openssl rand -base64 48`.
- `GATEWAY_PORT`, `EUREKA_PORT`, `POSTGRES_PORT`: host ports (defaults 8080, 8761, 5434). Change them if something else on the machine already uses those ports.
- `SERVICE_MEMORY_LIMIT`: memory limit per Java container (default `768m`).

Never commit `.env`.

## 2. Start

    docker compose up --build -d
    docker compose ps

The first build downloads base images and Maven dependencies and can take several minutes. Later builds reuse the cached dependencies, and all six images share a single Maven build.

Each container has a health check. The gateway starts only after Eureka and all four services report healthy, so wait until `docker compose ps` shows every service as `healthy` (usually one to two minutes).

## 3. Use

| What | URL |
|---|---|
| Swagger UI (all APIs) | http://localhost:8080/swagger-ui.html (or just http://localhost:8080/) |
| API base URL for Postman | http://localhost:8080 |
| Eureka dashboard | http://localhost:8761 |
| PostgreSQL (pgAdmin, psql) | localhost:5434, user and password from `.env` |

Replace the port numbers if you changed them in `.env`.

In Swagger UI, pick **Auth and Users**, **Campaigns**, **Contributions** or **Payments** from the definition selector at the top right. To call protected endpoints, run `POST /api/auth/login` (the admin email and password are in `.env`), copy `accessToken` from the response, click **Authorize** and paste the token without the word `Bearer`. Every "Try it out" request goes through the gateway, so the same JWT, role and account-status checks apply as for Postman.

Host ports come from `docker-compose.override.yml`, which `docker compose` loads automatically. `docker-compose.yml` itself publishes no ports, so platforms that run it with `-f docker-compose.yml` (such as Coolify, below) never clash with ports already used on the server.

On a plain remote server, open the gateway port in the firewall and browse to `http://<server-address>:8080/swagger-ui.html`. Eureka and PostgreSQL are bound to `127.0.0.1` on the host and are not reachable from other machines; use an SSH tunnel (for example `ssh -L 8761:localhost:8761 user@server`) to view the Eureka dashboard remotely. The business services are not published at all and are only reachable through the gateway.

## Deploy with Coolify

1. Create a resource from this Git repository with the **Docker Compose** build pack and Docker Compose location `/docker-compose.yml`.
2. Under **Environment Variables**, set `POSTGRES_USER`, `POSTGRES_PASSWORD`, `JWT_SECRET` (at least 32 random characters), `ADMIN_EMAIL` and `ADMIN_PASSWORD`. The port variables are not used on Coolify.
3. Give only the **api-gateway** service a domain, with the container port appended, for example `https://ventureseed.example.com:8080` (or click **Generate Domain** and add `:8080`). The `:8080` tells Coolify's proxy which container port to send traffic to; the public URL has no port. Leave Eureka, PostgreSQL and the business services without a domain.
4. Deploy, then open `https://<your-domain>/swagger-ui.html`.

The databases are created from `database/create-databases.sql`, which is built into the PostgreSQL image (`database/Dockerfile`), on the first start of an empty volume. If an earlier deployment already created the PostgreSQL volume without them, the services fail with `database "ventureseed_auth" does not exist`. In that case, delete that volume in Coolify (it holds no data yet) and deploy again.

## 4. Scale the campaign service (load-balancing demo)

    docker compose up -d --scale campaign-service=3

Refresh the Eureka dashboard and show the three CAMPAIGN-SERVICE instances. Requests sent through the gateway use Eureka discovery and Spring Cloud LoadBalancer to pick an instance; the instance IDs include a random suffix so replicas register separately. New instances become routable within a few seconds of turning healthy.

## 5. Operate

- Follow logs: `docker compose logs -f campaign-service` (each container keeps at most 3 × 10 MB of logs).
- Rebuild after code changes: `docker compose up --build -d`.
- Stop: `docker compose down`. PostgreSQL data stays in the `ventureseed-postgres` volume.
- Erase all demo data and re-create the databases: `docker compose down -v` (deletes the volume contents).

`database/create-databases.sql` is built into the PostgreSQL image and runs only the first time the volume is created. Flyway in each service creates and migrates its own tables at startup.

This setup is for a demo or a single host. It serves plain HTTP: put a TLS-terminating reverse proxy (or a cloud load balancer) in front of the gateway before exposing it on the internet. The payment service is a simulator; connect a real payment provider before processing real money.

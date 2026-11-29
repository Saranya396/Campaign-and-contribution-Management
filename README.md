# VentureSeed Capital Networks

Spring Boot 3.5 / Java 21 multi-module microservices demo. Configuration is in `application.properties`; no Docker is required. The payment service is a **simulator**, not a live payment processor.

## Services

| Service | Port | Purpose |
|---|---:|---|
| Eureka Server | 8761 | Service discovery |
| API Gateway | 8080 | Public entry point, JWT validation, routing and role gate |
| Auth Service | 8081 | Registration, login, bcrypt password hashes and account deactivation |
| Campaign Service | 8082 | Campaign lifecycle and target reservations |
| Contribution Service | 8083 | Contribution requests and history |
| Payment Service | 8084 | Idempotent simulated payment records |

Each business service owns a separate PostgreSQL database. Flyway creates its tables at startup. IDs across services are references, not cross-database foreign keys.

## Database setup

Install/start PostgreSQL and ensure it listens on port **5433**. In pgAdmin, connect to the server and run `database/create-databases.sql` in Query Tool. Or run the four CREATE DATABASE commands from that file in `psql`. No tables need to be created manually.

For this local demo, database username/password and the shared JWT signing key are already set in each service application.properties. The Auth Service also bootstraps `admin@ventureseed.local` with the demo password listed below. These hardcoded values are for local coursework only; replace them before any shared or production deployment.

## Import into Spring Tool Suite (STS)

1. Install JDK 21 and Maven (or configure STS with a Maven installation). Open STS.
2. Choose **File → Import → Maven → Existing Maven Projects**.
3. Select the `PS_42` folder and import the root `pom.xml` and all six modules.
4. Wait for Maven dependency resolution. If STS asks, choose Java 21 for the project JRE.
5. Confirm PostgreSQL host/port in the application.properties files; the local username, password, and JWT key are already filled in.
6. Run services in this order: `EurekaServerApplication`, `AuthServiceApplication`, `CampaignServiceApplication`, `PaymentServiceApplication`, `ContributionServiceApplication`, then `ApiGatewayApplication`. Each is a separate Spring Boot App run configuration.
7. Browse `http://localhost:8761` to see registered services. Call APIs at `http://localhost:8080`.

The four default database URLs use localhost:5433. Demo admin login: `admin@ventureseed.local` / `<configured admin password>`. The bootstrap inserts this account only when its email does not already exist.

## Postman and Swagger

Import `postman/VentureSeed.postman_collection.json`. The collection saves separate `creatorToken` and `contributorToken` values plus `creatorId`, `campaignId`, and `contributionId` (all generated record IDs are numeric). Run the requests in order: register/login creator, create campaign, register/login contributor, create contribution, then view contribution history. Registration generates a unique email on each run, so the demo can be repeated without manually changing the email. The collection includes examples for invalid amount, over-target rejection, and `simulatePaymentFailure: true` to verify payment failure and reservation release. Set the collection `baseUrl` to `http://localhost:8080`.

Open the **single combined Swagger UI** at `http://localhost:8080/swagger-ui.html` after all services are running. Select Auth, Campaigns, Contributions, or Payments from the API dropdown. Use the login response accessToken with the Swagger Authorize button for protected requests. When the services run directly from STS, individual service Swagger pages are also available on ports 8081–8084; under Docker Compose only the gateway is published.

## Roles

- `CREATOR`: create campaigns, edit/close owned campaigns, contribute, view own history.
- `CONTRIBUTOR`: browse and contribute, view own history.
- `ADMIN`: inspect users, campaigns and contributions and deactivate accounts. Public registration rejects `ADMIN`; set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in the Auth Service run configuration to create the initial admin at startup; it is created only when that email is absent. Use a strong password and keep the values out of source control.

Campaign updates and closure check ownership in the service. Account deletion is soft deactivation, preserving contribution records. JWT bearer tokens expire after five minutes; log in again to get a fresh token. Passwords use BCrypt. Never expose service ports publicly in production; the gateway is the intended public entry point.

## Contribution workflow

Contribution Service validates a positive amount, creates a pending record and requests a locked funding reservation from Campaign Service. Campaign checks collected plus reserved plus requested amount against the target. Payment Service records an idempotent simulated result. On success, Campaign finalizes the reservation and updates the total/status; on failure, the reservation is released. The end-to-end flow uses synchronous REST calls and compensation; it is a teaching/demo design, not a replacement for a production outbox, durable retries, or a real payment provider.

## Testing and 10-mark evidence

Run **Maven → Update Project**, then **Run As → Maven test** on the root project in STS. The modules contain test dependencies; add/extend service and end-to-end test cases for successful login, invalid/expired token, role denial, ownership denial, positive contribution, over-target rejection, payment idempotency/failure, and completion at target. Capture the Postman run and Eureka dashboard for demonstration. The rubric screenshot also has a MOOCs criterion: certificates and LMS submission must be completed separately by the student.


## Numeric IDs

User, campaign, contribution, payment, and reservation IDs are generated as sequential numeric database identity values (`BIGINT`). If you previously started the UUID version and Flyway already created the old tables, back up any data, recreate the four local demo databases, then run `database/create-databases.sql` again before starting the numeric-ID version.

## Rubric and load-balancing walkthrough
See docs/RUBRIC_EVIDENCE_AND_LOAD_BALANCING.md for a rubric map, evidence checklist, and exact STS steps to run two Campaign Service instances and verify Eureka load balancing.


## API Reference
See docs/API_REFERENCE.md for endpoint methods, bearer-token requirements, role permissions, Postman instructions, and JSON request examples.


## Added account and campaign insight features

- Creators and Contributors can deactivate their own profiles with `DELETE /api/auth/me`. Auth Service preserves their account and history; the Gateway checks account status before protected API calls and rejects the old token. `POST /api/auth/reactivate` restores the same account after verifying its email/password; log in again for a fresh token. Admin accounts cannot self-deactivate.
- Campaign owners can call `GET /api/contributions/campaign/{campaignId}/stats` to see successful contribution count, distinct contributor count, total raised, and averages. Failed contributions are excluded. Admin can view any campaign; Creators can view only their own.
## Docker Compose deployment

    cp .env.example .env      # then change the secrets in .env
    docker compose up --build -d

When `docker compose ps` shows every service as healthy, open Swagger UI at http://localhost:8080/swagger-ui.html and the Eureka dashboard at http://localhost:8761. See docs/docker-desktop.md for configuration, ports, remote-server access, Coolify deployment, scaling and data reset.

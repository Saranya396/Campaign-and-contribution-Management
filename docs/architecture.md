# Architecture and API overview

```mermaid
flowchart LR
  Client[Postman / Swagger UI] --> GW[API Gateway :8080]
  GW -->|JWT check + lb://| AU[Auth Service :8081]
  GW --> CA[Campaign Service :8082]
  GW --> CO[Contribution Service :8083]
  GW --> PA[Payment Service :8084]
  AU --> DA[(ventureseed_auth)]
  CA --> DC[(ventureseed_campaign)]
  CO --> DD[(ventureseed_contribution)]
  PA --> DP[(ventureseed_payment)]
  CO -->|reservation / finalize| CA
  CO -->|simulated charge| PA
  AU -. register .-> EU[Eureka :8761]
  CA -. register .-> EU
  CO -. register .-> EU
  PA -. register .-> EU
  GW -. discover instances .-> EU
```

## Public routes

| Method | Route | Permission |
|---|---|---|
| POST | `/api/auth/register` | Public; only CREATOR or CONTRIBUTOR may self-register |
| POST | `/api/auth/login` | Public; returns bearer JWT |
| GET | `/api/campaigns?status=ONGOING` | Any authenticated role |
| GET | `/api/campaigns/{id}` | Any authenticated role |
| POST | `/api/campaigns` | CREATOR or ADMIN |
| PUT / DELETE | `/api/campaigns/{id}` | Owning CREATOR or ADMIN |
| POST | `/api/contributions` | CREATOR or CONTRIBUTOR |
| GET | `/api/contributions/me` | Authenticated; own history only |
| GET | `/api/contributions/campaign/{id}` | Owning campaign creator or ADMIN |
| GET / DELETE | `/api/admin/users` and `/api/admin/users/{id}` | ADMIN |
| GET | `/api/admin/contributions` | ADMIN |

Campaign `status` accepts `ONGOING`, `COMPLETED`, or `DELETED`; a closed campaign remains stored for audit. `DELETE` closes a campaign or deactivates a user instead of removing records.

## Data ownership

Auth owns user credentials and active status. Campaign owns goals, totals, lifecycle state and reservations. Contribution owns contribution history. Payment owns payment attempt state. Cross-service identifiers are numeric ID references; no service writes another service's database.

# VentureSeed API Reference

This guide documents the APIs for Postman.

- Gateway base URL: http://localhost:8080
- For JSON requests, select Body → raw → JSON and send Content-Type: application/json.
- IDs are generated numeric values.
- Payment is simulated; the project does not collect real card or bank details.

## Bearer token use in Postman

1. Register as a CREATOR or CONTRIBUTOR. Registration does not need a token.
2. Log in. Login does not need a token.
3. Copy accessToken from the login response.
4. For a protected request, open Authorization → Bearer Token and paste only the token value. Postman adds the Bearer prefix.
5. Tokens expire after 300 seconds (5 minutes). Log in again after expiration.

Do not attach a token to registration or login. Public registration cannot create an ADMIN account.

## Auth Service

| Method and path | Token? | Role / notes |
|---|---|---|
| POST /api/auth/register | No | Creates CREATOR or CONTRIBUTOR. ADMIN is rejected. |
| POST /api/auth/login | No | Returns a bearer token. |
| DELETE /api/auth/me | Yes | CREATOR or CONTRIBUTOR deactivates their own account; existing JWTs stop working through Gateway. |
| POST /api/auth/reactivate | No | Reactivates the same profile with its existing email and password; then log in for a fresh token. |
| GET /api/admin/users | Yes | ADMIN only; lists Creator and Contributor accounts. |
| DELETE /api/admin/users/{userId} | Yes | ADMIN only; deactivates the account. |

### Deactivate or reactivate your account

Deactivate the currently logged-in Creator or Contributor with `DELETE {{baseUrl}}/api/auth/me`. Select Authorization → Bearer Token and paste the access token. The account is deactivated without deleting its campaign/contribution history. The Gateway checks account status, so existing tokens are rejected immediately for protected APIs. Admin accounts cannot self-deactivate.

To return later, reactivate the existing profile with `POST {{baseUrl}}/api/auth/reactivate` and the same email and password:

    {
      "email": "creator@example.com",
      "password": "CreatorPass44!"
    }

Then log in again to receive a new token. Reactivation keeps the original user ID and history. Only accounts deactivated by the account owner can use this route; an Admin-disabled account cannot self-reactivate. Public registration with an already-used email remains rejected.
### Register

POST {{baseUrl}}/api/auth/register

    {
      "name": "Demo Creator",
      "gender": "Other",
      "email": "creator@example.com",
      "password": "CreatorPass44!",
      "role": "CREATOR"
    }

Use role CONTRIBUTOR for a Contributor. Name and email are required. Email must be valid and password must contain at least 8 characters. The endpoint rejects role ADMIN.

### Login

POST {{baseUrl}}/api/auth/login

    {
      "email": "creator@example.com",
      "password": "CreatorPass44!"
    }

Example response:

    {
      "accessToken": "<copy-this-value-to-Postman-Bearer-Token>",
      "tokenType": "Bearer",
      "expiresIn": 300,
      "userId": 12,
      "role": "CREATOR"
    }

The local demo admin is provisioned by Auth Service, not by public registration:
- Email: admin@ventureseed.local
- Password: <configured admin password>

### List or deactivate profiles (ADMIN)

- GET {{baseUrl}}/api/admin/users
- DELETE {{baseUrl}}/api/admin/users/12

Use an ADMIN token. Neither request has a JSON body. Deactivation prevents login; it does not erase past contribution records.

## Campaign Service

All /api/campaigns endpoints require a bearer token.

| Method and path | Token role | JSON body |
|---|---|---|
| GET /api/campaigns?status=ONGOING | Any logged-in role | None |
| GET /api/campaigns?status=COMPLETED | Any logged-in role | None |
| GET /api/campaigns?status=DELETED | Any logged-in role | None |
| GET /api/campaigns?status=ALL | ADMIN only | None |
| GET /api/campaigns/{campaignId} | Any logged-in role | None |
| POST /api/campaigns | CREATOR or ADMIN | Campaign fields |
| PUT /api/campaigns/{campaignId} | Campaign owner or ADMIN | Campaign fields |
| DELETE /api/campaigns/{campaignId} | Campaign owner or ADMIN | None; closes campaign |
| GET /api/campaigns/_instance | Any logged-in role | None; shows the instance selected by load balancing |

### Create or update a campaign

POST {{baseUrl}}/api/campaigns

    {
      "title": "Community Garden",
      "description": "Build a shared garden for the neighborhood.",
      "benefit": "Fresh produce and community space",
      "targetAmount": 1000.00
    }

For updates, use PUT {{baseUrl}}/api/campaigns/1 with the same body. The service assigns the campaign ID, creator ID, collected amount, and status. The title, description, and benefit cannot be blank; targetAmount must be at least 0.01. Creators can change only their own ongoing campaigns. The campaign ID cannot be changed, and the target cannot be lowered below collected plus reserved contributions.

### List campaigns

Examples:

- GET {{baseUrl}}/api/campaigns?status=ONGOING
- GET {{baseUrl}}/api/campaigns?status=COMPLETED
- GET {{baseUrl}}/api/campaigns?status=DELETED
- GET {{baseUrl}}/api/campaigns?status=ALL (ADMIN only)

No body is required. If status is omitted, the service returns ongoing campaigns.

### Close a campaign

DELETE {{baseUrl}}/api/campaigns/1

Use the campaign owner's CREATOR token or an ADMIN token. No body is required.

### Show the load-balanced instance

GET {{baseUrl}}/api/campaigns/_instance

Use any valid bearer token and no body. Repeat the request with two Campaign Service instances running to see their instance IDs.

## Contribution Service

| Method and path | Token role | JSON body |
|---|---|---|
| POST /api/contributions | CREATOR or CONTRIBUTOR | Contribution fields |
| GET /api/contributions/me | Any logged-in role | None; caller's history |
| GET /api/contributions/campaign/{campaignId} | Campaign owner or ADMIN | None; successful contribution details |
| GET /api/contributions/campaign/{campaignId}/stats | Campaign owner or ADMIN | None; aggregate campaign statistics |
| GET /api/admin/contributions | ADMIN only | None; all contribution records |

### Contribute to a campaign

POST {{baseUrl}}/api/contributions

    {
      "campaignId": 1,
      "amount": 25.00,
      "simulatePaymentFailure": false
    }

campaignId must identify an ongoing campaign. amount must be at least 0.01. The contribution is rejected if collected plus reserved plus requested amount would exceed the campaign target. simulatePaymentFailure is optional and defaults to false. Set it to true only to demonstrate payment failure.

Contribution Service reserves the campaign amount, calls Payment Service, and then finalizes or releases the reservation. A successful response includes contribution ID, payment ID, status, and amount.

### View contributions

- GET {{baseUrl}}/api/contributions/me — caller's history; any logged-in role.
- GET {{baseUrl}}/api/contributions/campaign/1 — campaign owner or ADMIN.
- GET {{baseUrl}}/api/admin/contributions — ADMIN only.

These requests have no body. Creators can see contributor details only for their own campaigns.

### View campaign statistics

`GET {{baseUrl}}/api/contributions/campaign/1/stats` returns aggregate figures for campaign `1`. A CREATOR can request statistics only for a campaign they own; ADMIN can request any campaign. Only successful contributions are counted.

Example response:

    {
      "campaignId": 1,
      "successfulContributionCount": 3,
      "uniqueContributorCount": 2,
      "totalRaised": 60.00,
      "averagePerSuccessfulContribution": 20.00,
      "averagePerUniqueContributor": 30.00
    }

The first average is per successful payment/contribution record. The second is total raised divided by distinct contributor accounts.
## Payment Service

POST /api/payments/process requires a valid bearer token. In normal use Contribution Service calls it; use the contribution endpoint for regular testing. Payment is simulated and idempotent by contribution ID.

Direct request example (for service/API demonstration only):

    POST {{baseUrl}}/api/payments/process
    Authorization: Bearer <valid-token>
    Content-Type: application/json

    {
      "contributionId": 1,
      "amount": 25.00,
      "simulateFailure": false
    }

Do not call Payment directly to make a real payment. This service does not contact a bank or payment provider.

## Internal service endpoints

These endpoints are for service-to-service communication and are not routed by the API Gateway. Do not use them for normal Postman testing:

- POST /internal/campaigns/{campaignId}/reserve
- POST /internal/campaigns/reservations/{contributionId}/finalize?success=true|false

Contribution Service calls these while it processes a contribution.

## Common errors

| Status | Meaning |
|---|---|
| 400 Bad Request | Invalid JSON or invalid field, such as a zero/negative amount. |
| 401 Unauthorized | Missing, malformed, invalid, or expired token; or invalid login credentials. |
| 403 Forbidden | The token is valid, but its role or resource ownership does not allow this action. |
| 404 Not Found | Campaign, user, or reservation ID does not exist. |
| 409 Conflict | Duplicate email, campaign is closed, or contribution exceeds the target. |
| 502 Bad Gateway | A downstream service could not complete contribution processing. |
| 503 Service Unavailable | Gateway cannot verify account status because Auth Service is unavailable; the request is blocked for security. |

A 401 means log in again or provide a valid token. A 403 means use a role that is allowed to call that endpoint.

## Unified Swagger UI

After starting Eureka, all four business services, and the API Gateway, open the single combined API page:

- **http://localhost:8080/swagger-ui.html**

Use the API selector at the top to switch between **Auth and Users**, **Campaigns**, **Contributions**, and **Payments**. Each API group is backed by its service OpenAPI specification proxied through the Gateway. The service-specific Swagger pages on ports 8081–8084 also remain available for troubleshooting.

To execute protected operations, first call `POST /api/auth/login` in the Auth and Users group, copy `accessToken`, select **Authorize** (lock icon), and paste the token value only. Swagger adds the `Bearer` prefix. Public register/login endpoints need no token. Role and ownership restrictions are enforced by the Gateway and services, so Swagger does not bypass authorization. The Gateway is on port 8080; Eureka is at http://localhost:8761.
# Run VentureSeed with Docker Desktop

1. Start Docker Desktop and wait until Docker is running.
2. In the repository root, copy `.env.example` to `.env`. Change the PostgreSQL, JWT, and admin passwords. Use a random JWT secret with at least 32 characters. Never commit `.env`.
3. Open PowerShell in the repository root and run:

       docker compose up --build -d
       docker compose ps

   The first build downloads base images and Maven dependencies. It can take several minutes.

4. Open the service registry at http://localhost:8761 and the combined API docs at http://localhost:8080/swagger-ui.html. Send API requests through port 8080 (the API Gateway). Use the admin email and password from `.env` for admin login.
5. Show load balancing by starting multiple campaign service instances:

       docker compose up --build -d --scale campaign-service=3

   Refresh http://localhost:8761 and show the multiple CAMPAIGN-SERVICE instances. Requests sent through the gateway use Eureka discovery and Spring Cloud LoadBalancer to select an available instance. The instance IDs include a random suffix so replicas can register separately.
6. Follow service output with docker compose logs -f campaign-service. Stop the stack with docker compose down. PostgreSQL data stays in a named volume. To erase local demo data and reinitialize the databases, run docker compose down -v (this deletes the volume contents).

Docker Compose maps PostgreSQL to host port 5434 to avoid clashing with a local PostgreSQL already using 5433. The microservices connect to the Compose database internally on port 5432.

This setup is for local demonstration. It does not create an AWS deployment or a public URL. The payment service currently demonstrates orchestration and payment status behavior; connect a real payment provider before processing real money.
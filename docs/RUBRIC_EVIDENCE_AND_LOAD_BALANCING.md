# Rubric evidence and local load-balancing demonstration

This guide maps the supplied Review 1, Review 2, and Final Review rubrics to the VentureSeed code and shows what evidence to capture. The application is configured for local execution without Docker.

## Rubric mapping

### Review 1: Architecture, design, initial implementation

- **Microservices and discovery:** eureka-server is the registry. Auth, Campaign, Contribution, Payment, and Gateway are independent Maven modules registered by service name. Each client advertises 127.0.0.1 and uses a port-based instance ID to avoid an unresolvable Windows host name.
- **REST API methods:** Campaign endpoints provide list, get, create, update, and close; Auth provides register/login and admin profile management; Contribution provides contribute, history, campaign records, and admin records; Payment records simulated processing results. DTOs use Jakarta validation.
- **Security:** Auth stores BCrypt hashes and issues signed JWT bearer tokens. The Gateway validates signature and expiry and applies role gates. Services validate tokens again and enforce campaign ownership.
- **PostgreSQL and CRUD:** Each business service owns its own PostgreSQL database and Flyway schema. JPA repositories handle persistence. Campaign reservations are locked/transactional so concurrent requests cannot exceed the target.
- **Team/code management evidence:** This must come from the team's actual Git history: meaningful commits, branches, reviews, task assignments, and individual contributions. Do not invent this evidence.

### Review 2: Advanced implementation and integration

- **Service integration:** Gateway routes use lb://SERVICE-NAME; Contribution uses a LoadBalanced RestClient.Builder for Campaign and Payment calls.
- **Load balancing:** Run two Campaign Service instances with different ports. Both register under CAMPAIGN-SERVICE; Spring Cloud LoadBalancer distributes requests. GET /api/campaigns/_instance shows which instance answered.
- **JWT negative/positive coverage:** api-gateway has focused tests for public registration, missing/expired tokens, role denial, and allowed campaign creation. Other modules have service, JWT, reservation, payment, and Auth integration tests.
- **Validation and failure paths:** Contribution rejects non-positive values; Campaign rejects a reservation beyond the remaining target; simulated payment failure releases its reservation. The Postman collection includes successful and negative flow examples.
- **Review 1 implementation evidence:** Use the code map above and the end-to-end Postman walkthrough.

### Final Review: Complete implementation, new feature, code quality, deployment, demonstration

- **End-to-end feature:** Campaign creation and lifecycle, contribution processing, payment simulation, progress tracking, ownership checks, and history are integrated.
- **Domain feature to highlight:** Transactional target reservations plus compensation after payment failure prevent overfunding and release capacity on failure.
- **Quality/testing:** Run the full Maven test suite and capture the successful test summary. Review validation, role checks, ownership rules, and error responses in the code.
- **Cloud deployment:** The project is deliberately local/no-Docker per the project setup. The supplied 10-mark Final Review wording asks for cloud infrastructure and an accessible deployment URL; earning that item requires an actual cloud account/deployment and URL. This guide does not claim a deployment that was not performed.
- **Technical demonstration:** Import the repository/collection, show Eureka instances, demonstrate Postman success and failure flows, explain your own code, and show your genuine GitHub history.

## Local load-balancing demo in STS

1. Start PostgreSQL, then start Eureka, Auth, Campaign, Payment, Contribution, and Gateway.
2. Wait until all services show **UP** at http://localhost:8761.
3. In STS, run CampaignServiceApplication a second time using **Run Configurations → Spring Boot App → Arguments → Program arguments** and enter the argument --server.port=8085.
4. Ensure Eureka now lists two CAMPAIGN-SERVICE instances: ports 8082 and 8085. Both use the same campaign database.
5. Log in through Postman to get a fresh token.
6. Send this request several times: GET http://localhost:8080/api/campaigns/_instance. Authorization: **Bearer Token**, using the access token.
7. The JSON instanceId should alternate between campaign-service:8082 and campaign-service:8085. Capture the Eureka page and responses as load-balancing evidence.

If one instance is not listed, verify the second STS launch really uses port 8085 and wait for Eureka registration before sending requests.

## Build and test

From the PS_42 project root, run mvn test. In STS, use **Maven → Update Project**, then **Run As → Maven test** on the root project. Save the complete test summary for the review. The code-only assistant environment may not have the same Maven installation or database setup as the user's STS machine.

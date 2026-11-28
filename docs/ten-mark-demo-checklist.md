# 10-mark demonstration checklist

Before presenting, verify the assigned MOOCs independently and submit certificates/evidence to the LMS; the software cannot create that coursework evidence.

1. Show each application in STS with its own service entry point and `application.properties` configuration.
2. Start Eureka and all services; show all service registrations at `http://localhost:8761`.
3. In Postman, register/login as creator and contributor; show `accessToken` and use bearer authorization.
4. Show a contributor cannot create a campaign, then create one as a creator.
5. Show a different creator cannot edit or close someone else's campaign (ownership unit test / API case).
6. Make a valid contribution; show contribution status, payment ID, and campaign collected total.
7. Try zero and over-target amounts; show the validation/rejection response and unchanged campaign total.
8. Submit a contribution with `simulatePaymentFailure: true`; show FAILED status and that reservation was released.
9. Show user history, owner-only contributors, admin user/contribution endpoints, and account deactivation behavior.
10. In STS, run Maven tests and show the test results. Open service Swagger UIs and show the bearer security scheme.

Keep screenshots of Postman responses, Eureka registrations, Swagger, and STS test results. Do not report tests as passing until the Maven test run completes successfully on your machine.

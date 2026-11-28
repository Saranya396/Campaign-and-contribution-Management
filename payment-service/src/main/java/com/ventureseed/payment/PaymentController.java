package com.ventureseed.payment;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payments", description = "Simulated payment processor")
public class PaymentController {
    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping("/process")
    @Operation(
            summary = "Process a simulated payment",
            description = "Requires any valid bearer token. Normally called by Contribution Service. Repeating the same contributionId returns the existing payment result.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Simulated payment result returned")
    @ApiResponse(responseCode = "400", description = "Payment amount must be positive")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    public PaymentDtos.Result process(
            @Valid @RequestBody PaymentDtos.Process request,
            Authentication authentication) {
        return service.process(request);
    }
}

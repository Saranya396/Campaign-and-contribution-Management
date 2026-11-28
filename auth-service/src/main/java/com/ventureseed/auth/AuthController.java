package com.ventureseed.auth;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Public registration/login and account self-service")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a Creator or Contributor",
            description = "Public endpoint. ADMIN accounts are provisioned by an administrator.")
    @ApiResponse(responseCode = "200", description = "Account created")
    @ApiResponse(responseCode = "400", description = "Invalid request fields")
    @ApiResponse(responseCode = "403", description = "Public ADMIN registration is forbidden")
    @ApiResponse(responseCode = "409", description = "Email is already registered")
    public AuthDtos.Profile register(@Valid @RequestBody AuthDtos.Register request) {
        return service.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Log in and get a JWT",
            description = "Public endpoint. The accessToken is valid for 300 seconds.")
    @ApiResponse(responseCode = "200", description = "Login succeeded; returns the bearer access token")
    @ApiResponse(responseCode = "401", description = "Credentials are invalid or account is inactive")
    public AuthDtos.Token login(@Valid @RequestBody AuthDtos.Login request) {
        return service.login(request);
    }

    @DeleteMapping("/me")
    @Operation(summary = "Deactivate my account",
            description = "Creator or Contributor only. Deactivation preserves history, blocks login, and the Gateway rejects this account's existing JWT immediately.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Account deactivated")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    @ApiResponse(responseCode = "403", description = "Only Creator or Contributor accounts can self-deactivate")
    public Map<String, String> deactivateMine(Authentication authentication) {
        service.deactivateSelf(Long.valueOf(authentication.getName()));
        return Map.of("message", "Account deactivated. Existing access tokens are now rejected.");
    }

    @PostMapping("/reactivate")
    @Operation(summary = "Reactivate my deactivated account",
            description = "Public endpoint. Submit the same email and password to restore the existing profile and its history. Log in again afterward to receive a fresh JWT.")
    @ApiResponse(responseCode = "200", description = "Existing account reactivated")
    @ApiResponse(responseCode = "401", description = "Credentials are invalid")
    @ApiResponse(responseCode = "409", description = "Account is already active")
    public AuthDtos.Profile reactivate(@Valid @RequestBody AuthDtos.Login request) {
        return service.reactivate(request);
    }
}

@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "User Administration", description = "ADMIN-only profile listing and deactivation")
class AdminUserController {
    private final AuthService service;

    public AdminUserController(AuthService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List Creator and Contributor profiles",
            description = "Requires an ADMIN bearer token.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Profiles returned")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    @ApiResponse(responseCode = "403", description = "ADMIN role required")
    public List<AuthDtos.Profile> all() {
        return service.people();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate a user profile",
            description = "ADMIN bearer token required. Deactivation preserves records and immediately invalidates access through the Gateway.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Account deactivated")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    @ApiResponse(responseCode = "403", description = "ADMIN role required")
    @ApiResponse(responseCode = "404", description = "User ID does not exist")
    public Map<String, String> deactivate(
            @Parameter(description = "Numeric user ID") @PathVariable("id") Long id) {
        service.deactivate(id);
        return Map.of("message", "Account deactivated");
    }
}

@Hidden
@RestController
@RequestMapping("/internal/auth/users")
class InternalAuthStatusController {
    private final AuthService service;

    InternalAuthStatusController(AuthService service) {
        this.service = service;
    }

    @GetMapping("/{id}/active")
    public boolean active(@PathVariable("id") Long id, Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!admin && !authentication.getName().equals(id.toString())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the account owner may check account status");
        }
        return service.isActive(id);
    }
}
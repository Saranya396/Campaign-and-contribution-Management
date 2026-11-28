package com.ventureseed.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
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
@Tag(name = "Authentication", description = "Public account registration and JWT login")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @Operation(
            summary = "Register a Creator or Contributor",
            description = "Public endpoint. Register as CREATOR or CONTRIBUTOR. ADMIN cannot be created through public registration.")
    @ApiResponse(responseCode = "200", description = "Account created")
    @ApiResponse(responseCode = "400", description = "Invalid request fields")
    @ApiResponse(responseCode = "403", description = "Public ADMIN registration is forbidden")
    @ApiResponse(responseCode = "409", description = "Email is already registered")
    public AuthDtos.Profile register(@Valid @RequestBody AuthDtos.Register request) {
        return service.register(request);
    }

    @PostMapping("/login")
    @Operation(
            summary = "Log in and get a JWT",
            description = "Public endpoint. The response accessToken is valid for 300 seconds. Use it as a Bearer token on protected operations.")
    @ApiResponse(responseCode = "200", description = "Login succeeded; returns accessToken, tokenType, expiresIn, userId, and role")
    @ApiResponse(responseCode = "401", description = "Email/password is invalid or the account is inactive")
    public AuthDtos.Token login(@Valid @RequestBody AuthDtos.Login request) {
        return service.login(request);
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
    @Operation(
            summary = "List Creator and Contributor profiles",
            description = "Requires an ADMIN bearer token.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Profiles returned")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    @ApiResponse(responseCode = "403", description = "ADMIN role required")
    public List<AuthDtos.Profile> all() {
        return service.people();
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Deactivate a user profile",
            description = "Requires an ADMIN bearer token. Deactivation prevents login but preserves historical records.",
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

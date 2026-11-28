package com.ventureseed.contribution;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/contributions")
@Tag(name = "Contributions", description = "Create contributions and view contribution history")
public class ContributionController {
    private final ContributionService service;

    public ContributionController(ContributionService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(
            summary = "Contribute to a campaign",
            description = "CREATOR or CONTRIBUTOR role required. Amount must be positive and cannot cause the campaign target to be exceeded.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Contribution and simulated payment completed or recorded as failed")
    @ApiResponse(responseCode = "400", description = "Amount must be positive")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    @ApiResponse(responseCode = "403", description = "CREATOR or CONTRIBUTOR role required")
    @ApiResponse(responseCode = "409", description = "Campaign is closed or the contribution exceeds the remaining target")
    @ApiResponse(responseCode = "502", description = "Downstream payment or campaign service could not complete the request")
    public ContributionDtos.View create(
            @Valid @RequestBody ContributionDtos.Create request,
            Authentication authentication,
            HttpServletRequest servletRequest) {
        return service.contribute(
                Long.valueOf(authentication.getName()),
                request,
                servletRequest.getHeader("Authorization"));
    }

    @GetMapping("/me")
    @Operation(
            summary = "View my contribution history",
            description = "Returns contribution records belonging to the token owner.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Contribution history returned")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    public List<ContributionDtos.View> history(Authentication authentication) {
        return service.history(Long.valueOf(authentication.getName()));
    }

    @GetMapping("/campaign/{id}/stats")
    @Operation(
            summary = "View statistics for an owned campaign",
            description = "Returns successful contribution count, unique contributor count, total raised, and averages. CREATOR must own the campaign; ADMIN may view any campaign.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Campaign statistics returned")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    @ApiResponse(responseCode = "403", description = "Campaign owner or ADMIN role required")
    @ApiResponse(responseCode = "404", description = "Campaign does not exist")
    public ContributionDtos.CampaignStats stats(
            @Parameter(description = "Numeric campaign ID") @PathVariable("id") Long id,
            Authentication authentication,
            HttpServletRequest servletRequest) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        boolean creator = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CREATOR".equals(authority.getAuthority()));
        if (!admin && !creator) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Creator or admin role required");
        }
        return service.statsForCampaign(id, Long.valueOf(authentication.getName()), admin,
                servletRequest.getHeader("Authorization"));
    }
    @GetMapping("/campaign/{id}")
    @Operation(
            summary = "View contributors to a campaign",
            description = "The campaign owner or ADMIN only. Returns successful contributions and payment IDs.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Campaign contribution details returned")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    @ApiResponse(responseCode = "403", description = "Campaign owner or ADMIN role required")
    @ApiResponse(responseCode = "404", description = "Campaign does not exist")
    public List<ContributionDtos.View> campaign(
            @Parameter(description = "Numeric campaign ID") @PathVariable("id") Long id,
            Authentication authentication,
            HttpServletRequest servletRequest) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        boolean creator = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CREATOR".equals(authority.getAuthority()));
        if (!admin && !creator) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Creator or admin role required");
        }
        return service.forCampaign(
                id,
                Long.valueOf(authentication.getName()),
                admin,
                servletRequest.getHeader("Authorization"));
    }
}

@RestController
@RequestMapping("/api/admin/contributions")
@Tag(name = "Contribution Administration", description = "ADMIN-only contribution reporting")
class AdminContributionController {
    private final ContributionService service;

    AdminContributionController(ContributionService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(
            summary = "List all contributions",
            description = "ADMIN bearer token required.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "All contribution records returned")
    @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired")
    @ApiResponse(responseCode = "403", description = "ADMIN role required")
    public List<ContributionDtos.View> all() {
        return service.all();
    }
}

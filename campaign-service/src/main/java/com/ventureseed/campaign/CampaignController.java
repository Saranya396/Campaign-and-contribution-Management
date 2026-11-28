package com.ventureseed.campaign;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/campaigns")
@Tag(name = "Campaigns", description = "Campaign lifecycle and discovery")
public class CampaignController {
    private final CampaignService service;

    public CampaignController(CampaignService service) {
        this.service = service;
    }

    @GetMapping("/_instance")
    public Map<String, String> instance(
            @Value("${eureka.instance.instance-id:${spring.application.name}:${server.port}}") String instanceId) {
        return Map.of("service", "campaign-service", "instanceId", instanceId);
    }

    @GetMapping
    public List<CampaignDtos.View> list(
            @RequestParam(name = "status", defaultValue = "ONGOING") String status,
            Authentication authentication) {
        String normalized = status.toUpperCase();
        boolean admin = isAdmin(authentication);
        if ("ALL".equals(normalized) && !admin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admins may list all campaign statuses");
        }
        if (!Set.of("ALL", "ONGOING", "COMPLETED", "DELETED").contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "status must be ONGOING, COMPLETED, DELETED, or ALL");
        }
        return service.list(normalized);
    }

    @GetMapping("/{id}")
    public CampaignDtos.View get(@PathVariable("id") Long id) {
        return service.get(id);
    }

    @PostMapping
    public CampaignDtos.View create(@Valid @RequestBody CampaignDtos.Upsert request, Authentication authentication) {
        if (!isCreator(authentication) && !isAdmin(authentication)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Creator role required");
        }
        return service.create(request, userId(authentication));
    }

    @PutMapping("/{id}")
    public CampaignDtos.View update(
            @PathVariable("id") Long id,
            @Valid @RequestBody CampaignDtos.Upsert request,
            Authentication authentication) {
        return service.update(id, request, userId(authentication), isAdmin(authentication));
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable("id") Long id, Authentication authentication) {
        service.delete(id, userId(authentication), isAdmin(authentication));
        return Map.of("message", "Campaign closed");
    }

    private Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    private boolean isCreator(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CREATOR".equals(authority.getAuthority()));
    }
}

@Hidden
@RestController
@RequestMapping("/internal/campaigns")
class InternalCampaignController {
    private final CampaignService service;

    InternalCampaignController(CampaignService service) {
        this.service = service;
    }

    @PostMapping("/{id}/reserve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reserve(@PathVariable("id") Long id, @RequestBody CampaignDtos.Reservation request) {
        service.reserve(id, request);
    }

    @PostMapping("/reservations/{contributionId}/finalize")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void finalizeReservation(
            @PathVariable("contributionId") Long contributionId,
            @RequestParam("success") boolean success) {
        service.finalizeReservation(contributionId, success);
    }
}



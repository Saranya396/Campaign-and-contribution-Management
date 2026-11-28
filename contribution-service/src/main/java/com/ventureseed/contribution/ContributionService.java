package com.ventureseed.contribution;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ContributionService {
    private final ContributionRepository repo;
    private final RestClient http;
    private final String campaignUrl;
    private final String paymentUrl;

    public ContributionService(
            ContributionRepository repo,
            RestClient.Builder builder,
            @Value("${services.campaign-url:http://CAMPAIGN-SERVICE}") String campaignUrl,
            @Value("${services.payment-url:http://PAYMENT-SERVICE}") String paymentUrl) {
        this.repo = repo;
        this.http = builder.build();
        this.campaignUrl = campaignUrl;
        this.paymentUrl = paymentUrl;
    }

    @Transactional
    public ContributionDtos.View contribute(Long user, ContributionDtos.Create request, String bearer) {
        if (request.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive");
        }
        Contribution row = repo.save(new Contribution(user, request.campaignId(), request.amount()));
        try {
            http.post().uri(campaignUrl + "/internal/campaigns/" + request.campaignId() + "/reserve")
                    .header("Authorization", bearer)
                    .body(Map.of("contributionId", row.id, "amount", request.amount()))
                    .retrieve().toBodilessEntity();
            Map<?, ?> result = http.post().uri(paymentUrl + "/api/payments/process")
                    .header("Authorization", bearer)
                    .body(Map.of("contributionId", row.id, "amount", request.amount(),
                            "simulateFailure", request.simulatePaymentFailure()))
                    .retrieve().body(Map.class);
            row.paymentId = Long.valueOf(result.get("paymentId").toString());
            boolean successful = "SUCCESS".equals(result.get("status"));
            row.status = successful ? "SUCCESS" : "FAILED";
            row.updatedAt = Instant.now();
            repo.save(row);
            http.post().uri(campaignUrl + "/internal/campaigns/reservations/" + row.id
                            + "/finalize?success=" + successful)
                    .header("Authorization", bearer).retrieve().toBodilessEntity();
            return view(row, successful ? "Contribution successful" : "Payment failed: " + result.get("message"));
        } catch (RestClientResponseException exception) {
            failAndRelease(row, bearer);
            throw new ResponseStatusException(exception.getStatusCode(),
                    "Contribution rejected: " + exception.getResponseBodyAsString(), exception);
        } catch (Exception exception) {
            failAndRelease(row, bearer);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Contribution could not be completed: " + exception.getMessage(), exception);
        }
    }

    public List<ContributionDtos.View> all() {
        return repo.findAllByOrderByCreatedAtDesc().stream()
                .map(row -> view(row, "Admin contribution record")).toList();
    }

    public List<ContributionDtos.View> history(Long user) {
        return repo.findByUserIdOrderByCreatedAtDesc(user).stream()
                .map(row -> view(row, "Contribution history")).toList();
    }

    public List<ContributionDtos.View> forCampaign(Long campaign, Long requester, boolean admin, String bearer) {
        return successfulCampaignContributions(campaign, requester, admin, bearer).stream()
                .map(row -> view(row, "Successful contribution")).toList();
    }

    public ContributionDtos.CampaignStats statsForCampaign(
            Long campaign, Long requester, boolean admin, String bearer) {
        List<Contribution> successful = successfulCampaignContributions(campaign, requester, admin, bearer);
        return summarize(campaign, successful);
    }

    static ContributionDtos.CampaignStats summarize(Long campaignId, List<Contribution> contributions) {
        List<Contribution> successful = contributions.stream()
                .filter(row -> "SUCCESS".equals(row.status)).toList();
        BigDecimal total = successful.stream().map(row -> row.amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long transactionCount = successful.size();
        Set<Long> uniqueUsers = successful.stream().map(row -> row.userId).collect(Collectors.toSet());
        long contributorCount = uniqueUsers.size();
        BigDecimal averagePerContribution = transactionCount == 0
                ? BigDecimal.ZERO.setScale(2)
                : total.divide(BigDecimal.valueOf(transactionCount), 2, RoundingMode.HALF_UP);
        BigDecimal averagePerContributor = contributorCount == 0
                ? BigDecimal.ZERO.setScale(2)
                : total.divide(BigDecimal.valueOf(contributorCount), 2, RoundingMode.HALF_UP);
        return new ContributionDtos.CampaignStats(campaignId, transactionCount, contributorCount,
                total.setScale(2, RoundingMode.HALF_UP), averagePerContribution, averagePerContributor);
    }

    private List<Contribution> successfulCampaignContributions(
            Long campaign, Long requester, boolean admin, String bearer) {
        Map<?, ?> detail = http.get().uri(campaignUrl + "/api/campaigns/" + campaign)
                .header("Authorization", bearer).retrieve().body(Map.class);
        if (!admin && !requester.toString().equals(String.valueOf(detail.get("creatorUserId")))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the campaign owner or admin may view campaign contribution information");
        }
        return repo.findByCampaignIdAndStatusOrderByCreatedAtDesc(campaign, "SUCCESS");
    }

    private void failAndRelease(Contribution row, String bearer) {
        row.status = "FAILED";
        row.updatedAt = Instant.now();
        repo.save(row);
        try {
            http.post().uri(campaignUrl + "/internal/campaigns/reservations/" + row.id + "/finalize?success=false")
                    .header("Authorization", bearer).retrieve().toBodilessEntity();
        } catch (Exception ignored) {
            // Keep the original payment/campaign error as the API response.
        }
    }

    private ContributionDtos.View view(Contribution row, String message) {
        return new ContributionDtos.View(row.id, row.campaignId, row.userId, row.amount,
                row.status, row.paymentId, row.createdAt, message);
    }
}
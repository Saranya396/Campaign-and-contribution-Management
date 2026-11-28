package com.ventureseed.contribution;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public class ContributionDtos {
    public record Create(
            @NotNull Long campaignId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            boolean simulatePaymentFailure) {}

    public record View(
            Long contributionId,
            Long campaignId,
            Long userId,
            BigDecimal amount,
            String status,
            Long paymentId,
            Instant createdAt,
            String message) {}

    public record CampaignStats(
            Long campaignId,
            long successfulContributionCount,
            long uniqueContributorCount,
            BigDecimal totalRaised,
            BigDecimal averagePerSuccessfulContribution,
            BigDecimal averagePerUniqueContributor) {}
}
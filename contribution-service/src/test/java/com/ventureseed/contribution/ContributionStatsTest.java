package com.ventureseed.contribution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContributionStatsTest {
    @Test
    void summarizesSuccessfulPaymentsAndCountsUniqueContributors() {
        Contribution first = contribution(10L, "10.00", "SUCCESS");
        Contribution second = contribution(10L, "20.00", "SUCCESS");
        Contribution third = contribution(11L, "30.00", "SUCCESS");
        Contribution failed = contribution(12L, "500.00", "FAILED");

        ContributionDtos.CampaignStats stats = ContributionService.summarize(
                7L, List.of(first, second, third, failed));

        assertEquals(3, stats.successfulContributionCount());
        assertEquals(2, stats.uniqueContributorCount());
        assertEquals(new BigDecimal("60.00"), stats.totalRaised());
        assertEquals(new BigDecimal("20.00"), stats.averagePerSuccessfulContribution());
        assertEquals(new BigDecimal("30.00"), stats.averagePerUniqueContributor());
    }

    @Test
    void emptyCampaignHasZeroAmountsAndAverages() {
        ContributionDtos.CampaignStats stats = ContributionService.summarize(7L, List.of());

        assertEquals(0, stats.successfulContributionCount());
        assertEquals(0, stats.uniqueContributorCount());
        assertEquals(new BigDecimal("0.00"), stats.totalRaised());
        assertEquals(new BigDecimal("0.00"), stats.averagePerSuccessfulContribution());
        assertEquals(new BigDecimal("0.00"), stats.averagePerUniqueContributor());
    }

    private Contribution contribution(Long userId, String amount, String status) {
        Contribution row = new Contribution(userId, 7L, new BigDecimal(amount));
        row.status = status;
        return row;
    }
}
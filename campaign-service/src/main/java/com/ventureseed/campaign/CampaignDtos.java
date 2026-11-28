package com.ventureseed.campaign;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public class CampaignDtos {
	public record Upsert(@NotBlank String title, @NotBlank String description, @NotBlank String benefit,
			@NotNull @DecimalMin("0.01") BigDecimal targetAmount) {
	}

	public record View(Long id, String title, String description, String benefit, BigDecimal targetAmount,
			BigDecimal collectedAmount, String status, Long creatorUserId, Instant createdAt) {
	}

	public record Reservation(Long contributionId, @DecimalMin("0.01") BigDecimal amount) {
	}
}

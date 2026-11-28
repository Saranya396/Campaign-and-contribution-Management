package com.ventureseed.campaign;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "campaigns")
public class Campaign {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;
	@Column(nullable = false)
	String title;
	@Column(nullable = false, columnDefinition = "text")
	String description;
	@Column(nullable = false, columnDefinition = "text")
	String benefit;
	@Column(nullable = false, precision = 14, scale = 2)
	BigDecimal targetAmount;
	@Column(nullable = false, precision = 14, scale = 2)
	BigDecimal collectedAmount = BigDecimal.ZERO;
	@Column(nullable = false)
	Long creatorUserId;
	@Column(nullable = false)
	String status = "ONGOING";
	Instant createdAt = Instant.now();
	Instant updatedAt = Instant.now();
	@Version
	long version;

	protected Campaign() {
	}

	public Campaign(String t, String d, String b, BigDecimal a, Long owner) {
		title = t;
		description = d;
		benefit = b;
		targetAmount = a;
		creatorUserId = owner;
	}

	public Long getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public String getBenefit() {
		return benefit;
	}

	public BigDecimal getTargetAmount() {
		return targetAmount;
	}

	public BigDecimal getCollectedAmount() {
		return collectedAmount;
	}

	public Long getCreatorUserId() {
		return creatorUserId;
	}

	public String getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void update(String t, String d, String b, BigDecimal a) {
		title = t;
		description = d;
		benefit = b;
		targetAmount = a;
		updatedAt = Instant.now();
	}
}

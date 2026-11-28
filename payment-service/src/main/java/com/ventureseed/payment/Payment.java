package com.ventureseed.payment;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
public class Payment {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;
	@Column(nullable = false, unique = true)
	Long contributionId;
	@Column(nullable = false, precision = 14, scale = 2)
	BigDecimal amount;
	@Column(nullable = false)
	String paymentStatus;
	String providerReference;
	String failureReason;
	Instant createdAt = Instant.now();
	Instant updatedAt = Instant.now();

	protected Payment() {
	}

	public Payment(Long c, BigDecimal a, String s, String ref, String reason) {
		contributionId = c;
		amount = a;
		paymentStatus = s;
		providerReference = ref;
		failureReason = reason;
	}

	public Long getId() {
		return id;
	}

	public String getPaymentStatus() {
		return paymentStatus;
	}
}

package com.ventureseed.payment;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.math.BigDecimal;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class PaymentService {
	private final PaymentRepository repo;

	public PaymentService(PaymentRepository r) {
		repo = r;
	}

	@Transactional
	public PaymentDtos.Result process(PaymentDtos.Process p) {
		if (p.amount().signum() <= 0)
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment amount must be positive");
		var old = repo.findByContributionId(p.contributionId());
		if (old.isPresent()) {
			Payment x = old.get();
			return new PaymentDtos.Result(x.getId(), p.contributionId(), x.getPaymentStatus(), "Idempotent result");
		}
		boolean success = !p.simulateFailure();
		String status = success ? "SUCCESS" : "FAILED";
		String reason = success ? null : "Simulated payment failure requested";
		Payment x = repo.save(new Payment(p.contributionId(), p.amount(), status, "SIM-" + System.nanoTime(), reason));
		return new PaymentDtos.Result(x.getId(), p.contributionId(), status,
				success ? "SIMULATED payment processed" : reason);
	}
}

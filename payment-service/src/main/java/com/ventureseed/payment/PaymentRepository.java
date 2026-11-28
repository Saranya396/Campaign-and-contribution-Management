package com.ventureseed.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
	Optional<Payment> findByContributionId(Long id);
}

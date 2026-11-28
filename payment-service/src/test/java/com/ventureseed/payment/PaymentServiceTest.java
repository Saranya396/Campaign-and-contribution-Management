package com.ventureseed.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class PaymentServiceTest {
    @Test
    void simulatedPaymentCanSucceedOrFail() {
        PaymentRepository repo = mock(PaymentRepository.class);
        when(repo.findByContributionId(any())).thenReturn(Optional.empty());
        when(repo.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        PaymentService service = new PaymentService(repo);

        var successful = service.process(new PaymentDtos.Process(1L, new BigDecimal("10.00"), false));
        var failed = service.process(new PaymentDtos.Process(2L, new BigDecimal("12.00"), true));

        assertEquals("SUCCESS", successful.status());
        assertEquals("FAILED", failed.status());
        org.junit.jupiter.api.Assertions.assertTrue(failed.message().contains("failure"));
    }

    @Test
    void repeatedContributionReturnsExistingPaymentWithoutCreatingAnother() {
        PaymentRepository repo = mock(PaymentRepository.class);
        Payment existing = mock(Payment.class);
        when(repo.findByContributionId(42L)).thenReturn(Optional.of(existing));
        when(existing.getId()).thenReturn(101L);
        when(existing.getPaymentStatus()).thenReturn("SUCCESS");
        PaymentService service = new PaymentService(repo);

        var result = service.process(new PaymentDtos.Process(42L, new BigDecimal("20.00"), false));

        assertEquals(101L, result.paymentId());
        assertEquals("SUCCESS", result.status());
        verify(repo, never()).save(any());
    }

    @Test
    void rejectsNonPositivePaymentBeforePersistence() {
        PaymentRepository repo = mock(PaymentRepository.class);
        PaymentService service = new PaymentService(repo);

        assertThrows(ResponseStatusException.class,
                () -> service.process(new PaymentDtos.Process(5L, BigDecimal.ZERO, false)));
        verify(repo, never()).save(any());
    }
}

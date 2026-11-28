package com.ventureseed.contribution;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

class ContributionValidationTest {
    @Test
    void rejectsZeroAmountBeforeCallingOtherServices() {
        assertInvalidAmount(BigDecimal.ZERO);
    }

    @Test
    void rejectsNegativeAmountBeforeCallingOtherServices() {
        assertInvalidAmount(new BigDecimal("-1.00"));
    }

    private void assertInvalidAmount(BigDecimal amount) {
        ContributionRepository repository = mock(ContributionRepository.class);
        ContributionService service = new ContributionService(
                repository, RestClient.builder(), "http://campaign", "http://payment");

        assertThrows(ResponseStatusException.class,
                () -> service.contribute(1L, new ContributionDtos.Create(1L, amount, false), "Bearer test-token"));
        verifyNoInteractions(repository);
    }
}

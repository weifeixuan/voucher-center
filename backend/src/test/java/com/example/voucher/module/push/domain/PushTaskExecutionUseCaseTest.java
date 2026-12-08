package com.example.voucher.module.push.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PushTaskExecutionUseCaseTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 10, 0);
    private final PushTaskExecutionUseCase useCase = new PushTaskExecutionUseCase();

    @Test
    void successfulPushBecomesSuccess() {
        PushDecision decision = useCase.decide(task(1), PushResult.ok("EXT-1", "ID-1"),
                new PushRetryPolicy(5, List.of(60)), NOW);

        assertThat(decision.status()).isEqualTo(PushTaskStatus.SUCCESS);
        assertThat(decision.nextRetryTime()).isNull();
    }

    @Test
    void failedPushWithBudgetBecomesPendingRetry() {
        PushDecision decision = useCase.decide(task(1), PushResult.fail("E", "downstream busy"),
                new PushRetryPolicy(5, List.of(60)), NOW);

        assertThat(decision.status()).isEqualTo(PushTaskStatus.PENDING);
        assertThat(decision.nextRetryTime()).isEqualTo(NOW.plusSeconds(60));
    }

    @Test
    void failedPushWithoutBudgetBecomesFailed() {
        PushDecision decision = useCase.decide(task(6), PushResult.fail("E", "downstream down"),
                new PushRetryPolicy(5, List.of(60)), NOW);

        assertThat(decision.status()).isEqualTo(PushTaskStatus.FAILED);
        assertThat(decision.nextRetryTime()).isNull();
    }

    @Test
    void permanentFailureBecomesFailedWithoutRetry() {
        PushDecision decision = useCase.decide(task(1),
                PushResult.failPermanent("PLATFORM_NOT_SUPPORTED", "没有下游适配器"),
                new PushRetryPolicy(5, List.of(60)), NOW);

        assertThat(decision.status()).isEqualTo(PushTaskStatus.FAILED);
        assertThat(decision.nextRetryTime()).isNull();
    }

    private PushTask task(int attemptCount) {
        return new PushTask(1L, 1L, 10L, "REQ-1", PushTaskStatus.PUSHING, attemptCount,
                null, null, null, null, null, NOW, null);
    }
}

package com.example.voucher.module.push.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PushRetryPolicyTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 10, 0);

    @Test
    void firstRetryUsesFirstInterval() {
        PushRetryPolicy policy = new PushRetryPolicy(5, List.of(60, 300, 1800));

        assertThat(policy.nextRetryTime(1, NOW)).contains(NOW.plusSeconds(60));
    }

    @Test
    void laterRetriesUseMatchingInterval() {
        PushRetryPolicy policy = new PushRetryPolicy(5, List.of(60, 300, 1800));

        assertThat(policy.nextRetryTime(2, NOW)).contains(NOW.plusSeconds(300));
        assertThat(policy.nextRetryTime(3, NOW)).contains(NOW.plusSeconds(1800));
        assertThat(policy.nextRetryTime(4, NOW)).contains(NOW.plusSeconds(1800));
    }

    @Test
    void retryBudgetExhaustsAfterConfiguredRetries() {
        PushRetryPolicy policy = new PushRetryPolicy(5, List.of(60));

        assertThat(policy.exhausted(5)).isFalse();
        assertThat(policy.exhausted(6)).isTrue();
        assertThat(policy.nextRetryTime(6, NOW)).isEmpty();
    }

    @Test
    void attemptBudgetAllowsInitialAttemptAndConfiguredRetries() {
        PushRetryPolicy policy = new PushRetryPolicy(5, List.of(60));

        assertThat(policy.exceedsAttemptBudget(6)).isFalse();
        assertThat(policy.exceedsAttemptBudget(7)).isTrue();
    }

    @Test
    void zeroRetryPolicyHasNoIntervals() {
        PushRetryPolicy policy = new PushRetryPolicy(0, List.of());

        assertThat(policy.exhausted(1)).isTrue();
        assertThat(policy.nextRetryTime(1, NOW)).isEmpty();
    }

    @Test
    void positiveRetryRequiresIntervals() {
        assertThatThrownBy(() -> new PushRetryPolicy(1, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

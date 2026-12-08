package com.example.voucher.module.push.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PushTaskStatusTest {

    @Test
    void onlyFailedTaskCanBeManuallyRetried() {
        assertThat(PushTaskStatus.FAILED.canManualRetry()).isTrue();
        assertThat(PushTaskStatus.PENDING.canManualRetry()).isFalse();
        assertThat(PushTaskStatus.PUSHING.canManualRetry()).isFalse();
        assertThat(PushTaskStatus.SUCCESS.canManualRetry()).isFalse();
        assertThat(PushTaskStatus.CANCELED.canManualRetry()).isFalse();
    }
}

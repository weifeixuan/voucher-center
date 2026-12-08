package com.example.voucher.module.push.infrastructure;

import com.example.voucher.config.DownstreamProperties;
import com.example.voucher.module.push.domain.PushRetryPolicy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PushRetryPolicyResolverTest {

    @Test
    void bookPolicyOverridesDefaultPolicy() {
        DownstreamProperties properties = new DownstreamProperties(
                List.of(book("MOCK001", 2, List.of(10, 20))), policy(5, List.of(60)));
        PushRetryPolicyResolver resolver = new PushRetryPolicyResolver(properties);

        PushRetryPolicy policy = resolver.forBook("MOCK001");

        assertThat(policy.maxRetry()).isEqualTo(2);
        assertThat(policy.intervals()).containsExactly(10, 20);
    }

    @Test
    void missingBookPolicyFallsBackToDefault() {
        DownstreamProperties properties = new DownstreamProperties(
                List.of(book("MOCK001", null)), policy(5, List.of(60)));
        PushRetryPolicyResolver resolver = new PushRetryPolicyResolver(properties);

        PushRetryPolicy policy = resolver.forBook("MOCK001");

        assertThat(policy.maxRetry()).isEqualTo(5);
        assertThat(policy.intervals()).containsExactly(60);
    }

    @Test
    void noConfiguredPolicyMeansNoRetry() {
        PushRetryPolicyResolver resolver = new PushRetryPolicyResolver(
                new DownstreamProperties(List.of(), null));

        PushRetryPolicy policy = resolver.forBook("MOCK001");

        assertThat(policy.maxRetry()).isZero();
        assertThat(policy.exhausted(1)).isTrue();
    }

    private DownstreamProperties.Book book(String bookCode,
                                           DownstreamProperties.Book.RetryPolicy retryPolicy) {
        return new DownstreamProperties.Book(bookCode, "http://localhost", 1000L, 1000L,
                new DownstreamProperties.Book.Auth("user", "password"), retryPolicy);
    }

    private DownstreamProperties.Book book(String bookCode, int maxRetry, List<Integer> intervals) {
        return book(bookCode, policy(maxRetry, intervals));
    }

    private DownstreamProperties.Book.RetryPolicy policy(int maxRetry, List<Integer> intervals) {
        return new DownstreamProperties.Book.RetryPolicy(maxRetry, intervals);
    }
}

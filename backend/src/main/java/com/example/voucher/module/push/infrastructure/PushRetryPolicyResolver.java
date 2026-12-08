package com.example.voucher.module.push.infrastructure;

import com.example.voucher.config.DownstreamProperties;
import com.example.voucher.module.push.domain.PushRetryPolicy;
import com.example.voucher.module.push.domain.PushRetryPolicyPort;
import org.springframework.stereotype.Component;

/** 从下游配置解析账套重试策略。 */
@Component
public class PushRetryPolicyResolver implements PushRetryPolicyPort {

    private final DownstreamProperties properties;

    public PushRetryPolicyResolver(DownstreamProperties properties) {
        this.properties = properties;
    }

    @Override
    public PushRetryPolicy forBook(String bookCode) {
        DownstreamProperties.Book.RetryPolicy policy = properties.books().stream()
                .filter(book -> bookCode.equals(book.bookCode()))
                .map(DownstreamProperties.Book::retryPolicy)
                .filter(value -> value != null)
                .findFirst()
                .orElse(properties.defaultRetryPolicy());
        if (policy == null) {
            return new PushRetryPolicy(0, java.util.List.of());
        }
        return new PushRetryPolicy(policy.maxRetry(), policy.intervals());
    }
}

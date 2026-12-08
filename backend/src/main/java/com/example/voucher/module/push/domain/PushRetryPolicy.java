package com.example.voucher.module.push.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 推送重试策略。
 *
 * @param maxRetry  首次尝试之外允许的重试次数
 * @param intervals 每次重试的间隔秒数，用完后重复最后一个间隔
 */
public record PushRetryPolicy(int maxRetry, List<Integer> intervals) {

    public PushRetryPolicy {
        if (maxRetry < 0) {
            throw new IllegalArgumentException("maxRetry 不能小于 0");
        }
        if (maxRetry > 0 && (intervals == null || intervals.isEmpty())) {
            throw new IllegalArgumentException("允许重试时 intervals 不能为空");
        }
        intervals = intervals == null ? List.of() : List.copyOf(intervals);
    }

    /** 当前失败是否已经用完重试次数 */
    public boolean exhausted(int attemptCount) {
        return attemptCount > maxRetry;
    }

    /** 当前尝试次数是否已超过“首次尝试 + 重试次数”的总预算 */
    public boolean exceedsAttemptBudget(int attemptCount) {
        return attemptCount > maxRetry + 1;
    }

    /** 计算下一次重试时间；已用完重试次数时为空 */
    public Optional<LocalDateTime> nextRetryTime(int attemptCount, LocalDateTime now) {
        if (exhausted(attemptCount) || intervals.isEmpty()) {
            return Optional.empty();
        }
        int index = Math.min(Math.max(attemptCount - 1, 0), intervals.size() - 1);
        return Optional.of(now.plusSeconds(intervals.get(index)));
    }
}

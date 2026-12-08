package com.example.voucher.module.push.domain;

import java.time.LocalDateTime;

/** 根据下游结果决定推送任务的下一状态。 */
public class PushTaskExecutionUseCase {

    /** 计算成功、重试或最终失败的下一步 */
    public PushDecision decide(PushTask task, PushResult result, PushRetryPolicy policy,
                               LocalDateTime now) {
        if (result.success()) {
            return new PushDecision(PushTaskStatus.SUCCESS, null);
        }
        if (!result.retryable() || policy.exhausted(task.attemptCount())) {
            return new PushDecision(PushTaskStatus.FAILED, null);
        }
        LocalDateTime nextRetryTime = policy.nextRetryTime(task.attemptCount(), now)
                .orElseThrow(() -> new IllegalArgumentException("重试策略未给出重试时间"));
        return new PushDecision(PushTaskStatus.PENDING, nextRetryTime);
    }
}

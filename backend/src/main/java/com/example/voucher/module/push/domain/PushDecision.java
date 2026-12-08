package com.example.voucher.module.push.domain;

import java.time.LocalDateTime;

/**
 * 一次推送尝试后的处理决定。
 *
 * @param status        任务下一状态
 * @param nextRetryTime 重试时间；成功或最终失败时为空
 */
public record PushDecision(PushTaskStatus status, LocalDateTime nextRetryTime) {
}

package com.example.voucher.module.push.domain;

import java.time.LocalDateTime;

/**
 * 推送任务。
 *
 * @param id               任务主键
 * @param tenantId         所属租户
 * @param voucherId        待推送凭证
 * @param requestNo        下游幂等请求号，重试时保持不变
 * @param status           当前状态
 * @param attemptCount     已领取次数
 * @param nextRetryTime    下次可领取时间
 * @param extVoucherNo     下游凭证号
 * @param extVoucherId     下游凭证标识
 * @param errorCode        最近一次失败错误码
 * @param errorMsg         最近一次失败信息
 * @param lastAttemptTime  最近一次尝试时间
 * @param pushTime         推送成功时间
 */
public record PushTask(Long id, Long tenantId, Long voucherId, String requestNo,
                       PushTaskStatus status, int attemptCount, LocalDateTime nextRetryTime,
                       String extVoucherNo, String extVoucherId, String errorCode, String errorMsg,
                       LocalDateTime lastAttemptTime, LocalDateTime pushTime) {
}

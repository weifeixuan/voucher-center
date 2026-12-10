package com.example.voucher.module.push.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 推送任务的持久化端口。 */
public interface PushTaskStore {

    List<PushTask> claimDue(int limit);

    void markSuccess(PushTask task, PushResult result, String requestPayload,
                     String responsePayload);

    void markPendingRetry(PushTask task, PushResult result, LocalDateTime nextRetryTime,
                          String requestPayload, String responsePayload);

    void markFailed(PushTask task, PushResult result, String requestPayload,
                    String responsePayload);

    int recoverTimedOut(int timeoutSeconds);

    Optional<PushTask> findTask(Long tenantId, Long taskId);

    List<PushTaskView> findTasks(String status, String bookCode, String voucherNo,
                                 int offset, int size);

    long countTasks(String status, String bookCode, String voucherNo);

    void resetForRetry(Long tenantId, Long taskId);
}

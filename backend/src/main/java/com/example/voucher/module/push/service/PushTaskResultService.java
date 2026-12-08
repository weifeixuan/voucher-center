package com.example.voucher.module.push.service;

import com.example.voucher.module.push.domain.PushResult;
import com.example.voucher.module.push.domain.PushTask;
import com.example.voucher.module.push.domain.PushTaskStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 推送结果落库的事务边界。 */
@Service
public class PushTaskResultService {

    private final PushTaskStore store;

    public PushTaskResultService(PushTaskStore store) {
        this.store = store;
    }

    @Transactional
    public void recordSuccess(PushTask task, PushResult result, String requestPayload,
                              String responsePayload) {
        store.markSuccess(task, result, requestPayload, responsePayload);
    }

    @Transactional
    public void recordPendingRetry(PushTask task, PushResult result, LocalDateTime nextRetryTime,
                                   String requestPayload, String responsePayload) {
        store.markPendingRetry(task, result, nextRetryTime, requestPayload, responsePayload);
    }

    @Transactional
    public void recordFailed(PushTask task, PushResult result, String requestPayload,
                             String responsePayload) {
        store.markFailed(task, result, requestPayload, responsePayload);
    }
}

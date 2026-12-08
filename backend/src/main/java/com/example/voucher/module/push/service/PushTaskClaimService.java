package com.example.voucher.module.push.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.module.push.domain.PushTask;
import com.example.voucher.module.push.domain.PushTaskStore;
import com.example.voucher.module.push.domain.PushTaskView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** 推送任务领取和查询的事务边界。 */
@Service
public class PushTaskClaimService {

    private final PushTaskStore store;

    public PushTaskClaimService(PushTaskStore store) {
        this.store = store;
    }

    @Transactional
    public List<PushTask> claimDue(int limit) {
        return TenantContext.runWithoutTenantAndContext(() -> store.claimDue(limit));
    }

    @Transactional
    public int recoverTimedOut(int timeoutSeconds) {
        return TenantContext.runWithoutTenantAndContext(
                () -> store.recoverTimedOut(timeoutSeconds));
    }

    @Transactional(readOnly = true)
    public Optional<PushTask> findTask(Long tenantId, Long taskId) {
        return store.findTask(tenantId, taskId);
    }

    @Transactional(readOnly = true)
    public List<PushTaskView> listTasks(String status, String bookCode, int limit) {
        return store.findTasks(status, bookCode, limit);
    }

    @Transactional
    public void resetForRetry(Long tenantId, Long taskId) {
        store.resetForRetry(tenantId, taskId);
    }
}

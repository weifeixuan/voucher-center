package com.example.voucher.module.push.service;

import com.example.voucher.common.context.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 定时扫描并派发推送任务。 */
@Component
@ConditionalOnProperty(name = "voucher.push.enabled", havingValue = "true", matchIfMissing = true)
public class PushTaskScheduler {

    private static final Logger log = LoggerFactory.getLogger(PushTaskScheduler.class);

    private final PushTaskApplicationService pushTaskApplicationService;

    public PushTaskScheduler(PushTaskApplicationService pushTaskApplicationService) {
        this.pushTaskApplicationService = pushTaskApplicationService;
    }

    @Scheduled(fixedDelayString = "${voucher.push.scan-interval-ms:5000}",
            initialDelayString = "${voucher.push.initial-delay-ms:5000}")
    public void dispatch() {
        try {
            TenantContext.runWithoutTenantAndContext(() -> {
                pushTaskApplicationService.recoverTimedOutTasks();
                pushTaskApplicationService.dispatchDueTasks();
                return null;
            });
        } catch (RuntimeException e) {
            log.error("推送任务扫描失败", e);
        }
    }
}

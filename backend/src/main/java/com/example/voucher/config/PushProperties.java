package com.example.voucher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 推送调度配置。
 *
 * @param enabled       是否启用定时派发
 * @param batchSize     单次领取任务数
 * @param timeoutSeconds PUSHING 超时回收秒数
 */
@ConfigurationProperties(prefix = "voucher.push")
public record PushProperties(boolean enabled, int batchSize, int timeoutSeconds) {

    public PushProperties {
        batchSize = batchSize <= 0 ? 20 : batchSize;
        timeoutSeconds = timeoutSeconds <= 0 ? 300 : timeoutSeconds;
    }
}

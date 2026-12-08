package com.example.voucher.module.event.infrastructure;

import com.example.voucher.module.event.domain.PushTaskRegistrarPort;
import com.example.voucher.module.push.infrastructure.mapper.PushTaskMapper;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 创建待推送任务的适配器。 */
@Component
public class PushTaskRegistrarAdapter implements PushTaskRegistrarPort {

    private final PushTaskMapper pushTaskMapper;

    public PushTaskRegistrarAdapter(PushTaskMapper pushTaskMapper) {
        this.pushTaskMapper = pushTaskMapper;
    }

    @Override
    public void registerPending(long tenantId, long voucherId, String requestNo) {
        Map<String, Object> row = new java.util.LinkedHashMap<>();
        row.put("tenantId", tenantId);
        row.put("voucherId", voucherId);
        row.put("requestNo", requestNo);
        pushTaskMapper.insert(row);
    }
}

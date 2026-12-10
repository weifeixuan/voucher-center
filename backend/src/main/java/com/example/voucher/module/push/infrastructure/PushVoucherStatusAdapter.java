package com.example.voucher.module.push.infrastructure;

import com.example.voucher.module.push.infrastructure.mapper.PushTaskMapper;
import com.example.voucher.module.voucher.domain.VoucherPushStatus;
import com.example.voucher.module.voucher.domain.VoucherPushStatusPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 用推送任务表实现凭证模块的推送摘要端口。 */
@Component
public class PushVoucherStatusAdapter implements VoucherPushStatusPort {

    private final PushTaskMapper pushTaskMapper;

    public PushVoucherStatusAdapter(PushTaskMapper pushTaskMapper) {
        this.pushTaskMapper = pushTaskMapper;
    }

    @Override
    public Map<Long, VoucherPushStatus> findByVoucherIds(Long tenantId,
                                                         List<Long> voucherIds) {
        if (voucherIds.isEmpty()) {
            return Map.of();
        }
        return pushTaskMapper.findSummariesByVoucherIds(tenantId, voucherIds).stream()
                .collect(Collectors.toMap(row -> row.getVoucherId(),
                        row -> new VoucherPushStatus(row.getStatus(), row.getAttemptCount(),
                                row.getExtVoucherNo(), row.getErrorMsg(), row.getPushTime()),
                        (left, right) -> left));
    }
}

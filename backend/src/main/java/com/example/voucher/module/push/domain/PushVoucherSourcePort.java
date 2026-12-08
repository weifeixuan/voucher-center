package com.example.voucher.module.push.domain;

import java.util.Optional;

/** 读取待推送凭证的端口。 */
public interface PushVoucherSourcePort {

    Optional<PushVoucherSource> load(long tenantId, long voucherId, String requestNo);
}

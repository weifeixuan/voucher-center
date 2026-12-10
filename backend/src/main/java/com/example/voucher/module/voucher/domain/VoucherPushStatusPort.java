package com.example.voucher.module.voucher.domain;

import java.util.List;
import java.util.Map;

/** 凭证查询所需的推送状态端口。 */
public interface VoucherPushStatusPort {

    Map<Long, VoucherPushStatus> findByVoucherIds(Long tenantId, List<Long> voucherIds);
}

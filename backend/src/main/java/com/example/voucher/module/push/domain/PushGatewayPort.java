package com.example.voucher.module.push.domain;

import com.example.voucher.common.enums.TargetSystem;

/** 调用下游推送的端口。 */
public interface PushGatewayPort {

    PushResult push(TargetSystem platform, VoucherPushRequest request);
}

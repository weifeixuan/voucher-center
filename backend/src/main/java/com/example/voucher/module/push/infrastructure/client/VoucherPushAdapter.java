package com.example.voucher.module.push.infrastructure.client;

import com.example.voucher.common.enums.TargetSystem;

/**
 * 下游适配器接口。每个下游平台（金蝶、用友、模拟下游）各有一个实现。
 *
 * <p>推送流程只调用这个接口，不关心下游的报文格式、鉴权方式和接口地址。
 * 新增一个下游平台时，只需要再写一个实现类，推送流程不用改。
 */
public interface VoucherPushAdapter {

    /** 这个适配器对应哪个平台 */
    TargetSystem platform();

    /** 推送一张凭证 */
    PushResult push(VoucherPushRequest request);
}

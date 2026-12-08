package com.example.voucher.module.push.domain;

import com.example.voucher.common.enums.TargetSystem;

/**
 * 推送需要的凭证来源数据。
 *
 * @param platform 下游平台
 * @param bookCode 账套编码
 * @param request  下游请求
 */
public record PushVoucherSource(TargetSystem platform, String bookCode, VoucherPushRequest request) {
}

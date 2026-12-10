package com.example.voucher.module.event.service;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.common.enums.BizModel;
import com.example.voucher.common.enums.EventType;
import com.example.voucher.module.event.domain.EventCommand;

import java.util.HashSet;
import java.util.Set;

/** 事件推送的用例级校验。 */
public final class EventCommandValidator {

    private EventCommandValidator() {
    }

    /** 校验当前版本暂不支持的用例和幂等键内的取值唯一性。 */
    public static void validate(EventCommand command) {
        BizModel.fromCode(command.bizModel());
        EventType.fromCode(command.eventType());
        if (command.refEventNo() != null && !command.refEventNo().isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "红冲事件暂不支持");
        }
        Set<String> items = new HashSet<>();
        for (var amount : command.amounts()) {
            if (!items.add(amount.item())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "金额项重复：" + amount.item());
            }
        }
        Set<String> dimensions = new HashSet<>();
        for (var dimension : command.dimensions()) {
            if (!dimensions.add(dimension.code())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "维度重复：" + dimension.code());
            }
        }
    }
}

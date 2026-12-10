package com.example.voucher.common.enums;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;

/** 业务事件类型。 */
public enum EventType {

    DISBURSED("放款"),
    REPAY("还款"),
    REPAY_REVERSAL("还款冲销"),
    COMMENCED("起租"),
    RENT_RECEIVED("收租");

    private final String desc;

    EventType(String desc) {
        this.desc = desc;
    }

    public String desc() {
        return desc;
    }

    public static EventType fromCode(String code) {
        for (EventType value : values()) {
            if (value.name().equals(code)) {
                return value;
            }
        }
        throw new BizException(ErrorCode.PARAM_INVALID, "不支持的事件类型：" + code);
    }
}

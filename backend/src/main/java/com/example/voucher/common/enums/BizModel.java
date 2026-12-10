package com.example.voucher.common.enums;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;

/** 业务模型。 */
public enum BizModel {

    LOAN("贷款"),
    LEASE("融资租赁");

    private final String desc;

    BizModel(String desc) {
        this.desc = desc;
    }

    public String desc() {
        return desc;
    }

    public static BizModel fromCode(String code) {
        for (BizModel value : values()) {
            if (value.name().equals(code)) {
                return value;
            }
        }
        throw new BizException(ErrorCode.PARAM_INVALID, "不支持的业务模型：" + code);
    }
}

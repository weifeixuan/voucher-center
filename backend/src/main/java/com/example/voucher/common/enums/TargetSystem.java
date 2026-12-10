package com.example.voucher.common.enums;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;

/**
 * 下游平台类型。账套表 target_system 字段和配置文件里的 platform 都使用这些取值。
 */
public enum TargetSystem {

    /** 金蝶云星空（K/3 Cloud） */
    KINGDEE_K3("金蝶云星空"),
    /** 用友 NC */
    YONYOU_NC("用友 NC"),
    /** 模拟下游：不调用真实系统，只用于开发和测试环境 */
    MOCK("模拟下游");

    private final String desc;

    TargetSystem(String desc) {
        this.desc = desc;
    }

    public String desc() {
        return desc;
    }

    public static TargetSystem fromCode(String code) {
        for (TargetSystem value : values()) {
            if (value.name().equals(code)) {
                return value;
            }
        }
        throw new BizException(ErrorCode.PARAM_INVALID, "不支持的目标平台：" + code);
    }
}

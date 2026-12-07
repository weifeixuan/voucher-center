package com.example.voucher.common.enums;

/**
 * 下游平台类型。账套表 target_system 字段和配置文件里的 platform 都使用这些取值。
 */
public enum TargetSystem {

    /** 金蝶云星空（K/3 Cloud） */
    KINGDEE_K3,
    /** 用友 NC */
    YONYOU_NC,
    /** 模拟下游：不调用真实系统，只用于开发和测试环境 */
    MOCK
}

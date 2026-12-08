package com.example.voucher.module.event.domain;

import java.util.Set;

/** 业务事件状态。 */
public enum EventStatus {

    RECEIVED,
    GENERATED,
    NOT_MATCHED,
    FAILED,
    REVERSED;

    private static final Set<EventStatus> TERMINAL_STATUSES = Set.of(GENERATED, REVERSED);

    /** 已生成或已冲销的事件是终态，重复推送时直接重放结果。 */
    public boolean isTerminal() {
        return TERMINAL_STATUSES.contains(this);
    }
}

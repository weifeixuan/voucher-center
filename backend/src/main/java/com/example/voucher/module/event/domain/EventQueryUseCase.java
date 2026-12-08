package com.example.voucher.module.event.domain;

import java.util.Optional;

/** 业务事件查询用例。 */
public class EventQueryUseCase {

    private final TenantBookGatePort tenantBookGate;
    private final EventRepository eventRepository;

    public EventQueryUseCase(TenantBookGatePort tenantBookGate, EventRepository eventRepository) {
        this.tenantBookGate = tenantBookGate;
        this.eventRepository = eventRepository;
    }

    /** 按幂等键查询事件；其他租户的数据视为不存在。 */
    public Optional<EventResult> query(String tenantCode, String sourceSystem,
                                       String sourceEventNo) {
        TenantSummary tenant = tenantBookGate.resolveEnabledTenant(tenantCode);
        return eventRepository.findByKey(tenant.tenantId(),
                        new EventCommand(null, sourceSystem, sourceEventNo, null, null, null,
                                null, null, null, null, null, null, null))
                .map(event -> {
                    String voucherNo = event.status().isTerminal()
                            ? eventRepository.findVoucherNo(tenant.tenantId(), event.id()).orElse("")
                            : "";
                    return new EventResult(sourceSystem, sourceEventNo, event.status(), voucherNo,
                            event.errorMsg() == null ? "" : event.errorMsg());
                });
    }
}

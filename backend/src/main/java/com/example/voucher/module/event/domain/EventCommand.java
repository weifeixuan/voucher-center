package com.example.voucher.module.event.domain;

import java.time.LocalDate;
import java.util.List;

/** 上游推送事件的领域命令。 */
public record EventCommand(
        String tenantCode,
        String sourceSystem,
        String sourceEventNo,
        String bizModel,
        String eventType,
        String bookCode,
        LocalDate bizDate,
        String docType,
        String docNo,
        String refEventNo,
        List<EventAmount> amounts,
        List<EventDimension> dimensions,
        String rawPayload) {

    public EventCommand {
        amounts = amounts == null ? List.of() : List.copyOf(amounts);
        dimensions = dimensions == null ? List.of() : List.copyOf(dimensions);
    }
}

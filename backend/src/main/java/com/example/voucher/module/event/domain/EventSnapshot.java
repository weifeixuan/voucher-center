package com.example.voucher.module.event.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 事件在路由和凭证生成时使用的领域快照。 */
public record EventSnapshot(
        String bizModel,
        String eventType,
        LocalDate bizDate,
        List<EventAmount> amounts,
        Map<String, EventDimensionValue> dimensionValues) {

    public EventSnapshot {
        amounts = amounts == null ? List.of() : List.copyOf(amounts);
        dimensionValues = dimensionValues == null ? Map.of() : Map.copyOf(dimensionValues);
    }

    public static EventSnapshot from(EventCommand command) {
        return new EventSnapshot(command.bizModel(), command.eventType(), command.bizDate(),
                command.amounts(),
                command.dimensions().stream()
                        .collect(Collectors.toMap(EventDimension::code,
                                dimension -> new EventDimensionValue(dimension.valueCode(),
                                        dimension.valueName()),
                                (first, second) -> first)));
    }
}

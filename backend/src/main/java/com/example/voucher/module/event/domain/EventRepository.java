package com.example.voucher.module.event.domain;

import java.util.Optional;
import java.util.List;
import java.util.Map;

/** 业务事件持久化端口。 */
public interface EventRepository {

    Optional<EventRecord> findByKey(long tenantId, EventCommand command);

    EventRecord insert(TenantBookContext context, EventCommand command);

    void updateRequest(TenantBookContext context, long eventId, EventCommand command);

    void updateResult(long eventId, EventStatus status, Long matchedTemplateId, String errorMsg);

    Optional<String> findVoucherNo(long tenantId, long eventId);

    Map<Long, String> findVoucherNos(long tenantId, List<Long> eventIds);
}

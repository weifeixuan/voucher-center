package com.example.voucher.module.event.infrastructure;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.event.domain.EventCommand;
import com.example.voucher.module.event.domain.EventRecord;
import com.example.voucher.module.event.domain.EventRepository;
import com.example.voucher.module.event.domain.EventStatus;
import com.example.voucher.module.event.domain.TenantBookContext;
import com.example.voucher.module.event.infrastructure.mapper.BizEventMapper;
import com.example.voucher.module.event.infrastructure.entity.BizEventRow;
import com.example.voucher.module.voucher.infrastructure.mapper.VoucherMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** 业务事件的 MyBatis 适配器。 */
@Component
public class DbEventRepository implements EventRepository {

    private final BizEventMapper bizEventMapper;
    private final VoucherMapper voucherMapper;
    private final ObjectMapper objectMapper;

    public DbEventRepository(BizEventMapper bizEventMapper, VoucherMapper voucherMapper,
                             ObjectMapper objectMapper) {
        this.bizEventMapper = bizEventMapper;
        this.voucherMapper = voucherMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<EventRecord> findByKey(long tenantId, EventCommand command) {
        return Optional.ofNullable(bizEventMapper.findByKey(tenantId,
                        command.sourceSystem(), command.sourceEventNo()))
                .map(this::toRecord);
    }

    @Override
    public EventRecord insert(TenantBookContext context, EventCommand command) {
        Map<String, Object> row = eventFields(context, command);
        bizEventMapper.insert(row);
        long id = ((Number) row.get("id")).longValue();
        return new EventRecord(id, EventStatus.RECEIVED, null);
    }

    @Override
    public void updateRequest(TenantBookContext context, long eventId, EventCommand command) {
        Map<String, Object> row = eventFields(context, command);
        row.put("id", eventId);
        bizEventMapper.updateRequest(row);
    }

    @Override
    public void updateResult(long eventId, EventStatus status, Long matchedTemplateId,
                             String errorMsg) {
        bizEventMapper.updateResult(eventId, status.name(), matchedTemplateId, errorMsg);
    }

    @Override
    public Optional<String> findVoucherNo(long tenantId, long eventId) {
        return Optional.ofNullable(
                voucherMapper.findVoucherNoByEventId(tenantId, eventId));
    }

    @Override
    public Map<Long, String> findVoucherNos(long tenantId, List<Long> eventIds) {
        if (eventIds.isEmpty()) {
            return Map.of();
        }
        return voucherMapper.findVoucherNosByEventIds(tenantId, eventIds).stream()
                .collect(Collectors.toMap(row -> row.getEventId(), row -> row.getVoucherNo(),
                        (left, right) -> left));
    }

    private EventRecord toRecord(BizEventRow row) {
        return new EventRecord(row.getId(), EventStatus.valueOf(row.getStatus()), row.getErrorMsg());
    }

    private Map<String, Object> eventFields(TenantBookContext context, EventCommand command) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", context.tenantId());
        row.put("sourceSystem", command.sourceSystem());
        row.put("sourceEventNo", command.sourceEventNo());
        row.put("bizModel", command.bizModel());
        row.put("eventType", command.eventType());
        row.put("bookId", context.bookId());
        row.put("docType", command.docType());
        row.put("docNo", command.docNo());
        row.put("bizDate", command.bizDate());
        row.put("amountsJson", writeJson(command.amounts()));
        row.put("dimsJson", writeJson(command.dimensions()));
        row.put("rawPayload", command.rawPayload() == null || command.rawPayload().isBlank()
                ? writeJson(command)
                : command.rawPayload());
        return row;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "请求序列化失败");
        }
    }
}

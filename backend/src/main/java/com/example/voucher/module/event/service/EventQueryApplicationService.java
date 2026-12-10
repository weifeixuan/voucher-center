package com.example.voucher.module.event.service;

import com.example.voucher.common.api.PageResult;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.enums.BizModel;
import com.example.voucher.common.enums.EventType;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.event.infrastructure.entity.EventDetailRow;
import com.example.voucher.module.event.infrastructure.entity.EventListRow;
import com.example.voucher.module.event.infrastructure.mapper.BizEventMapper;
import com.example.voucher.module.event.domain.EventRepository;
import com.example.voucher.module.event.service.dto.EventDetailResponse;
import com.example.voucher.module.event.service.dto.EventListItemResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
/** 事件只读查询。 */
@Service
public class EventQueryApplicationService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final BizEventMapper eventMapper;
    private final EventRepository eventRepository;
    private final ObjectMapper objectMapper;

    public EventQueryApplicationService(BizEventMapper eventMapper,
                                        EventRepository eventRepository,
                                        ObjectMapper objectMapper) {
        this.eventMapper = eventMapper;
        this.eventRepository = eventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PageResult<EventListItemResponse> list(String sourceSystem, String status, String bookCode,
                                                  String sourceEventNo, String bizModel,
                                                  String eventType, LocalDate dateFrom,
                                                  LocalDate dateTo,
                                                  Integer page, Integer size) {
        int pageNo = normalizePage(page);
        int pageSize = normalizeSize(size);
        int offset = (pageNo - 1) * pageSize;
        List<EventListRow> rows = eventMapper.findPage(sourceSystem, status, bookCode,
                sourceEventNo, bizModel, eventType, dateFrom, dateTo, offset, pageSize);
        long total = eventMapper.countPage(sourceSystem, status, bookCode, sourceEventNo,
                bizModel, eventType, dateFrom, dateTo);
        Map<Long, String> voucherNos = loadVoucherNos(rows);
        List<EventListItemResponse> items = rows.stream()
                .map(row -> toItem(row, voucherNos.get(row.getId())))
                .toList();
        return new PageResult<>(items, total, pageNo, pageSize);
    }

    @Transactional(readOnly = true)
    public EventDetailResponse detail(Long id) {
        EventDetailRow row = eventMapper.findDetailById(id);
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "事件不存在：" + id);
        }
        Long tenantId = requireTenantId();
        String voucherNo = eventRepository.findVoucherNo(tenantId, id).orElse(null);
        return new EventDetailResponse(row.getId(), row.getSourceSystem(), row.getSourceEventNo(),
                row.getBizModelCode(), BizModel.fromCode(row.getBizModelCode()).desc(),
                row.getEventTypeCode(), EventType.fromCode(row.getEventTypeCode()).desc(),
                row.getBookCode(), row.getBizDate(), row.getDocType(), row.getDocNo(),
                row.getStatus(), row.getMatchedTemplateId(), voucherNo, row.getErrorMsg(),
                readList(row.getAmountsJson(), new TypeReference<>() {
                }), readList(row.getDimsJson(), new TypeReference<>() {
                }), row.getRawPayload(), row.getCreateTime(), row.getUpdateTime());
    }

    private Map<Long, String> loadVoucherNos(List<EventListRow> rows) {
        if (rows.isEmpty()) {
            return Map.of();
        }
        List<Long> eventIds = rows.stream().map(EventListRow::getId).toList();
        return eventRepository.findVoucherNos(requireTenantId(), eventIds);
    }

    private EventListItemResponse toItem(EventListRow row, String voucherNo) {
        return new EventListItemResponse(row.getId(), row.getSourceSystem(), row.getSourceEventNo(),
                row.getBizModelCode(), BizModel.fromCode(row.getBizModelCode()).desc(),
                row.getEventTypeCode(), EventType.fromCode(row.getEventTypeCode()).desc(),
                row.getBookCode(), row.getBizDate(), row.getStatus(), row.getMatchedTemplateId(),
                voucherNo, row.getErrorMsg(), row.getCreateTime());
    }

    private <T> List<T> readList(String json, TypeReference<List<T>> type) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "事件扩展数据解析失败");
        }
    }

    private Long requireTenantId() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "缺少租户上下文");
        }
        return tenantId;
    }

    private int normalizePage(Integer page) {
        if (page == null) {
            return 1;
        }
        if (page < 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "page 必须大于等于 1");
        }
        return page;
    }

    private int normalizeSize(Integer size) {
        if (size == null) {
            return DEFAULT_PAGE_SIZE;
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BizException(ErrorCode.PARAM_INVALID, "size 必须在 1 到 100 之间");
        }
        return size;
    }
}

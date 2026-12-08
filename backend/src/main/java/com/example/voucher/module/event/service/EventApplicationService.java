package com.example.voucher.module.event.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.event.domain.EventAmount;
import com.example.voucher.module.event.domain.EventCommand;
import com.example.voucher.module.event.domain.EventDimension;
import com.example.voucher.module.event.domain.EventGenerationUseCase;
import com.example.voucher.module.event.domain.EventQueryUseCase;
import com.example.voucher.module.event.domain.EventResult;
import com.example.voucher.module.event.service.dto.EventPushRequest;
import com.example.voucher.module.event.service.dto.EventResultResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;

@Service
public class EventApplicationService {

    private final EventGenerationUseCase eventGenerationUseCase;
    private final EventQueryUseCase eventQueryUseCase;
    private final ObjectMapper objectMapper;

    public EventApplicationService(EventGenerationUseCase eventGenerationUseCase,
                                   EventQueryUseCase eventQueryUseCase,
                                   ObjectMapper objectMapper) {
        this.eventGenerationUseCase = eventGenerationUseCase;
        this.eventQueryUseCase = eventQueryUseCase;
        this.objectMapper = objectMapper;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EventResultResponse push(EventPushRequest request) {
        EventCommand command = toCommand(request, writeJson(request));
        EventCommandValidator.validate(command);
        try {
            return toResponse(eventGenerationUseCase.handle(command));
        } finally {
            TenantContext.clear();
        }
    }

    @Transactional(readOnly = true)
    public EventResultResponse query(String tenantCode, String sourceSystem, String sourceEventNo) {
        try {
            return toResponse(eventQueryUseCase.query(tenantCode, sourceSystem, sourceEventNo)
                    .orElseThrow(() -> new BizException(ErrorCode.EVENT_NOT_FOUND,
                            "事件不存在：" + sourceEventNo)));
        } finally {
            TenantContext.clear();
        }
    }

    private EventCommand toCommand(EventPushRequest request, String rawPayload) {
        List<EventAmount> amounts = request.amounts().stream()
                .map(amount -> new EventAmount(amount.item(), amount.amount()))
                .toList();
        List<EventDimension> dimensions = request.dimensions() == null ? List.of()
                : request.dimensions().stream()
                        .map(dimension -> new EventDimension(dimension.code(),
                                dimension.valueCode(), dimension.valueName()))
                        .toList();
        return new EventCommand(request.tenantCode(), request.sourceSystem(),
                request.sourceEventNo(), request.bizModel(), request.eventType(),
                request.bookCode(), request.bizDate(), request.docType(), request.docNo(),
                request.refEventNo(), amounts, dimensions, rawPayload);
    }

    private EventResultResponse toResponse(EventResult result) {
        return new EventResultResponse(result.sourceSystem(), result.sourceEventNo(),
                result.status().name(), result.voucherNo(), result.errorMsg());
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new com.example.voucher.common.exception.BizException(
                    com.example.voucher.common.exception.ErrorCode.SYSTEM_ERROR,
                    "请求序列化失败");
        }
    }
}

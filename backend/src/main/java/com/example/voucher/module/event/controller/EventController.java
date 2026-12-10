package com.example.voucher.module.event.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.module.event.service.dto.EventPushRequest;
import com.example.voucher.module.event.service.dto.EventDetailResponse;
import com.example.voucher.module.event.service.dto.EventListItemResponse;
import com.example.voucher.module.event.service.dto.EventResultResponse;
import com.example.voucher.module.event.service.EventApplicationService;
import com.example.voucher.module.event.service.EventQueryApplicationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventApplicationService eventApplicationService;
    private final EventQueryApplicationService eventQueryApplicationService;

    public EventController(EventApplicationService eventApplicationService,
                           EventQueryApplicationService eventQueryApplicationService) {
        this.eventApplicationService = eventApplicationService;
        this.eventQueryApplicationService = eventQueryApplicationService;
    }

    @PostMapping
    public ApiResponse<EventResultResponse> push(@Valid @RequestBody EventPushRequest request) {
        return ApiResponse.ok(eventApplicationService.push(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_event:view')")
    public ApiResponse<PageResult<EventListItemResponse>> list(
            @RequestParam(required = false) String sourceSystem,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String bookCode,
            @RequestParam(required = false) String sourceEventNo,
            @RequestParam(required = false) String bizModel,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateTo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(eventQueryApplicationService.list(sourceSystem, status, bookCode,
                sourceEventNo, bizModel, eventType, dateFrom, dateTo, page, size));
    }

    @GetMapping("/by-id/{id}")
    @PreAuthorize("hasAuthority('SCOPE_event:view')")
    public ApiResponse<EventDetailResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(eventQueryApplicationService.detail(id));
    }

    @GetMapping("/{sourceEventNo}")
    public ApiResponse<EventResultResponse> query(@PathVariable String sourceEventNo,
                                                  @RequestParam String sourceSystem,
                                                  @RequestParam String tenantCode) {
        return ApiResponse.ok(eventApplicationService.query(tenantCode, sourceSystem, sourceEventNo));
    }
}

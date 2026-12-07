package com.example.voucher.module.event.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.module.event.controller.dto.EventPushRequest;
import com.example.voucher.module.event.controller.dto.EventResultResponse;
import com.example.voucher.module.event.service.EventApplicationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventApplicationService eventApplicationService;

    public EventController(EventApplicationService eventApplicationService) {
        this.eventApplicationService = eventApplicationService;
    }

    @PostMapping
    public ApiResponse<EventResultResponse> push(@Valid @RequestBody EventPushRequest request) {
        return ApiResponse.ok(eventApplicationService.push(request));
    }

    @GetMapping("/{sourceEventNo}")
    public ApiResponse<EventResultResponse> query(@PathVariable String sourceEventNo,
                                                  @RequestParam String sourceSystem,
                                                  @RequestParam String tenantCode) {
        return ApiResponse.ok(eventApplicationService.query(tenantCode, sourceSystem, sourceEventNo));
    }
}

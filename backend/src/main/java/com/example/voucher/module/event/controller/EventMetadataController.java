package com.example.voucher.module.event.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.module.event.service.EventMetadataApplicationService;
import com.example.voucher.module.event.service.dto.EventMetadataResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 业务模型和事件类型选项。 */
@RestController
@RequestMapping("/api/v1/event-options")
public class EventMetadataController {

    private final EventMetadataApplicationService eventMetadataApplicationService;

    public EventMetadataController(
            EventMetadataApplicationService eventMetadataApplicationService) {
        this.eventMetadataApplicationService = eventMetadataApplicationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_event:view')")
    public ApiResponse<EventMetadataResponse> options() {
        return ApiResponse.ok(eventMetadataApplicationService.options());
    }
}

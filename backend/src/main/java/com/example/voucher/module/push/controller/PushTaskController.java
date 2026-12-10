package com.example.voucher.module.push.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.module.push.service.PushTaskApplicationService;
import com.example.voucher.module.push.service.dto.PushTaskResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 推送任务监控与人工重试。 */
@RestController
@RequestMapping("/api/v1/push-tasks")
public class PushTaskController {

    private final PushTaskApplicationService pushTaskApplicationService;

    public PushTaskController(PushTaskApplicationService pushTaskApplicationService) {
        this.pushTaskApplicationService = pushTaskApplicationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_push:view')")
    public ApiResponse<PageResult<PushTaskResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String bookCode,
            @RequestParam(required = false) String voucherNo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(pushTaskApplicationService.listTasks(status, bookCode, voucherNo,
                page, size));
    }

    @PostMapping("/{id}/retry")
    @PreAuthorize("hasAuthority('SCOPE_push:retry')")
    public ApiResponse<Void> retry(@PathVariable Long id) {
        pushTaskApplicationService.retryTask(id);
        return ApiResponse.ok(null);
    }
}

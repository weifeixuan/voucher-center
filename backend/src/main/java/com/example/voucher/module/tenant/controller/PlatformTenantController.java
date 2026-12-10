package com.example.voucher.module.tenant.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.module.tenant.service.TenantProvisionApplicationService;
import com.example.voucher.module.tenant.service.TenantQueryApplicationService;
import com.example.voucher.module.tenant.service.dto.TenantCreatedResponse;
import com.example.voucher.module.tenant.service.dto.TenantListItemResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/platform/tenants")
public class PlatformTenantController {

    private final TenantProvisionApplicationService provisionApplicationService;
    private final TenantQueryApplicationService tenantQueryApplicationService;

    public PlatformTenantController(
            TenantProvisionApplicationService provisionApplicationService,
            TenantQueryApplicationService tenantQueryApplicationService) {
        this.provisionApplicationService = provisionApplicationService;
        this.tenantQueryApplicationService = tenantQueryApplicationService;
    }

    public record CreateTenantRequest(@NotBlank String tenantCode, @NotBlank String tenantName,
                                      @NotBlank String adminUsername, @NotBlank String adminPassword,
                                      @NotBlank String adminRealName) {
    }

    public record UpdateStatusRequest(@NotBlank String status) {
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_platform:tenant:manage')")
    public ApiResponse<TenantCreatedResponse> create(
            @Valid @RequestBody CreateTenantRequest request) {
        Long tenantId = provisionApplicationService.provision(request.tenantCode(),
                request.tenantName(), request.adminUsername(), request.adminPassword(),
                request.adminRealName());
        return ApiResponse.ok(new TenantCreatedResponse(tenantId));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_platform:tenant:manage')")
    public ApiResponse<PageResult<TenantListItemResponse>> list(
            @RequestParam(required = false) String tenantCode,
            @RequestParam(required = false) String tenantName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(tenantQueryApplicationService.list(tenantCode, tenantName, status,
                page, size));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_platform:tenant:manage')")
    public ApiResponse<Void> updateStatus(@PathVariable Long id,
                                          @Valid @RequestBody UpdateStatusRequest request) {
        provisionApplicationService.updateStatus(id, request.status());
        return ApiResponse.ok(null);
    }
}

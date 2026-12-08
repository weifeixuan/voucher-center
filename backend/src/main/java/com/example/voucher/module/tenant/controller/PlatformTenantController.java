package com.example.voucher.module.tenant.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.module.auth.domain.PasswordHasher;
import com.example.voucher.module.tenant.domain.TenantProvisionUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform/tenants")
public class PlatformTenantController {

    private final TenantProvisionUseCase provisionUseCase;
    private final com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper tenantMapper;
    private final PasswordHasher passwordHasher;

    public PlatformTenantController(TenantProvisionUseCase provisionUseCase,
                                    com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper tenantMapper,
                                    PasswordHasher passwordHasher) {
        this.provisionUseCase = provisionUseCase;
        this.tenantMapper = tenantMapper;
        this.passwordHasher = passwordHasher;
    }

    public record CreateTenantRequest(@NotBlank String tenantCode, @NotBlank String tenantName,
                                      @NotBlank String adminUsername, @NotBlank String adminPassword,
                                      @NotBlank String adminRealName) {
    }

    public record UpdateStatusRequest(@NotBlank String status) {
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_platform:tenant:manage')")
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody CreateTenantRequest request) {
        Long tenantId = provisionUseCase.provision(request.tenantCode(), request.tenantName(),
                request.adminUsername(), passwordHasher.hash(request.adminPassword()),
                request.adminRealName());
        return ApiResponse.ok(Map.of("tenantId", tenantId));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_platform:tenant:manage')")
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(com.example.voucher.common.context.TenantContext
                .runWithoutTenant(() -> tenantMapper.findAll()).stream()
                .map(row -> Map.<String, Object>of(
                        "id", row.getId(), "tenantCode", row.getTenantCode(),
                        "tenantName", row.getTenantName(), "status", row.getStatus()))
                .toList());
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_platform:tenant:manage')")
    public ApiResponse<Void> updateStatus(@PathVariable Long id,
                                          @Valid @RequestBody UpdateStatusRequest request) {
        if (!"ENABLED".equals(request.status()) && !"DISABLED".equals(request.status())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "状态不合法");
        }
        provisionUseCase.updateStatus(id, request.status());
        return ApiResponse.ok(null);
    }
}

package com.example.voucher.module.system.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.system.domain.RoleRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/roles")
public class RoleController {

    private final RoleRepository roleRepository;

    public RoleController(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public record CreateRoleRequest(@NotBlank String roleCode, @NotBlank String roleName,
                                    String remark) {
    }

    public record UpdatePermissionsRequest(@NotEmpty List<String> permissions) {
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_system:role:manage')")
    public ApiResponse<List<Map<String, Object>>> list() {
        Long tenantId = requireTenant();
        return ApiResponse.ok(roleRepository.findByTenant(tenantId).stream()
                .map(role -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", role.id());
                    row.put("roleCode", role.roleCode());
                    row.put("roleName", role.roleName());
                    row.put("builtIn", role.builtIn());
                    row.put("permissions", roleRepository.permissions(tenantId, role.id()));
                    return row;
                }).toList());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_system:role:manage')")
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody CreateRoleRequest request) {
        Long tenantId = requireTenant();
        Long roleId = roleRepository.createRole(tenantId, request.roleCode(), request.roleName(),
                request.remark(), false, TenantContext.getUserId());
        return ApiResponse.ok(Map.of("roleId", roleId));
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('SCOPE_system:role:manage')")
    public ApiResponse<Void> replacePermissions(@PathVariable Long id,
                                                @Valid @RequestBody UpdatePermissionsRequest request) {
        Long tenantId = requireTenant();
        var role = roleRepository.findById(tenantId, id)
                .filter(item -> tenantId.equals(item.tenantId()))
                .orElseThrow(() -> new BizException(ErrorCode.ROLE_NOT_FOUND, "角色不存在：" + id));
        if (role.builtIn()) {
            throw new BizException(ErrorCode.INVALID_STATE, "内置角色不允许修改权限");
        }
        roleRepository.replacePermissions(tenantId, id, request.permissions());
        return ApiResponse.ok(null);
    }

    private Long requireTenant() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING, "缺少租户上下文");
        }
        return tenantId;
    }
}

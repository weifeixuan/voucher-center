package com.example.voucher.module.system.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.module.auth.domain.PasswordHasher;
import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.domain.UserRepository;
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
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordHasher passwordHasher;

    public UserController(UserRepository userRepository, RoleRepository roleRepository,
                          PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordHasher = passwordHasher;
    }

    public record CreateUserRequest(@NotBlank String username, @NotBlank String realName,
                                    @NotBlank String password,
                                    @NotEmpty @Valid List<Long> roleIds) {
    }

    public record UpdateStatusRequest(@NotBlank String status) {
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_system:user:manage')")
    public ApiResponse<List<Map<String, Object>>> list() {
        requireTenant();
        Long tenantId = TenantContext.getTenantId();
        return ApiResponse.ok(userRepository.findByTenant(tenantId).stream()
                .map(user -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", user.userId());
                    row.put("username", user.username());
                    row.put("realName", user.realName());
                    row.put("status", user.status());
                    row.put("mustChangePassword", user.mustChangePassword());
                    return row;
                }).toList());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_system:user:manage')")
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody CreateUserRequest request) {
        Long tenantId = requireTenant();
        if (userRepository.findByUsername(request.username()).isPresent()) {
            throw new BizException(ErrorCode.USERNAME_EXISTS, "用户名已存在：" + request.username());
        }
        validateRoles(tenantId, request.roleIds());
        Long userId = userRepository.createUser(tenantId, request.username(),
                passwordHasher.hash(request.password()), request.realName(), "TENANT", true,
                TenantContext.getUserId(), request.roleIds());
        return ApiResponse.ok(Map.of("userId", userId));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_system:user:manage')")
    public ApiResponse<Void> updateStatus(@PathVariable Long id,
                                          @Valid @RequestBody UpdateStatusRequest request) {
        Long tenantId = requireTenant();
        if (!"ENABLED".equals(request.status()) && !"DISABLED".equals(request.status())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "状态不合法");
        }
        userRepository.updateStatus(tenantId, id, request.status());
        return ApiResponse.ok(null);
    }

    public record ResetPasswordRequest(@NotBlank String password) {
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasAuthority('SCOPE_system:user:manage')")
    public ApiResponse<Void> resetPassword(@PathVariable Long id,
                                           @Valid @RequestBody ResetPasswordRequest request) {
        Long tenantId = requireTenant();
        userRepository.resetPassword(tenantId, id, passwordHasher.hash(request.password()),
                TenantContext.getUserId());
        return ApiResponse.ok(null);
    }

    private Long requireTenant() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING, "缺少租户上下文");
        }
        return tenantId;
    }

    private void validateRoles(Long tenantId, List<Long> roleIds) {
        for (Long roleId : roleIds) {
            roleRepository.findById(tenantId, roleId)
                    .filter(role -> tenantId.equals(role.tenantId()))
                    .orElseThrow(() -> new BizException(ErrorCode.ROLE_NOT_FOUND,
                            "角色不存在：" + roleId));
        }
    }
}

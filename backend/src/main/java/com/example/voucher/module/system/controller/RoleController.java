package com.example.voucher.module.system.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.module.system.service.RoleApplicationService;
import com.example.voucher.module.system.service.dto.RoleCreatedResponse;
import com.example.voucher.module.system.service.dto.RoleListItemResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
public class RoleController {

    private final RoleApplicationService roleApplicationService;

    public RoleController(RoleApplicationService roleApplicationService) {
        this.roleApplicationService = roleApplicationService;
    }

    public record CreateRoleRequest(@NotBlank String roleCode, @NotBlank String roleName,
                                    String remark) {
    }

    public record UpdatePermissionsRequest(@NotEmpty List<String> permissions) {
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_system:role:view')")
    public ApiResponse<PageResult<RoleListItemResponse>> list(
            @RequestParam(required = false) String roleCode,
            @RequestParam(required = false) String roleName,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(roleApplicationService.list(roleCode, roleName, page, size));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_system:role:manage')")
    public ApiResponse<RoleCreatedResponse> create(
            @Valid @RequestBody CreateRoleRequest request) {
        return ApiResponse.ok(roleApplicationService.create(request.roleCode(), request.roleName(),
                request.remark()));
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('SCOPE_system:role:manage')")
    public ApiResponse<Void> replacePermissions(@PathVariable Long id,
                                                @Valid @RequestBody UpdatePermissionsRequest request) {
        roleApplicationService.replacePermissions(id, request.permissions());
        return ApiResponse.ok(null);
    }
}

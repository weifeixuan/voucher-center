package com.example.voucher.module.system.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.module.system.service.UserApplicationService;
import com.example.voucher.module.system.service.dto.UserCreatedResponse;
import com.example.voucher.module.system.service.dto.UserListItemResponse;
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
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserApplicationService userApplicationService;

    public UserController(UserApplicationService userApplicationService) {
        this.userApplicationService = userApplicationService;
    }

    public record CreateUserRequest(@NotBlank String username, @NotBlank String realName,
                                    @NotBlank String password,
                                    @NotEmpty @Valid List<Long> roleIds) {
    }

    public record UpdateStatusRequest(@NotBlank String status) {
    }

    public record ResetPasswordRequest(@NotBlank String password) {
    }

    public record UpdateRolesRequest(@NotEmpty List<Long> roleIds) {
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_system:user:view')")
    public ApiResponse<PageResult<UserListItemResponse>> list(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String realName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(userApplicationService.list(username, realName, status, page, size));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_system:user:manage')")
    public ApiResponse<UserCreatedResponse> create(
            @Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok(userApplicationService.create(request.username(), request.realName(),
                request.password(), request.roleIds()));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_system:user:manage')")
    public ApiResponse<Void> updateStatus(@PathVariable Long id,
                                          @Valid @RequestBody UpdateStatusRequest request) {
        userApplicationService.updateStatus(id, request.status());
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasAuthority('SCOPE_system:user:manage')")
    public ApiResponse<Void> resetPassword(@PathVariable Long id,
                                           @Valid @RequestBody ResetPasswordRequest request) {
        userApplicationService.resetPassword(id, request.password());
        return ApiResponse.ok(null);
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('SCOPE_system:user:manage')")
    public ApiResponse<Void> replaceRoles(@PathVariable Long id,
                                          @Valid @RequestBody UpdateRolesRequest request) {
        userApplicationService.replaceRoles(id, request.roleIds());
        return ApiResponse.ok(null);
    }
}

package com.example.voucher.module.system.controller;

import com.example.voucher.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class PasswordController {

    private final com.example.voucher.module.system.service.AuthApplicationService authApplicationService;

    public PasswordController(
            com.example.voucher.module.system.service.AuthApplicationService authApplicationService) {
        this.authApplicationService = authApplicationService;
    }

    public record ChangePasswordRequest(@NotBlank String oldPassword,
                                        @NotBlank String newPassword) {
    }

    @PostMapping("/password")
    public ApiResponse<Void> change(@Valid @RequestBody ChangePasswordRequest request,
                                    JwtAuthenticationToken token) {
        authApplicationService.changeOwnPassword(token, request.oldPassword(), request.newPassword());
        return ApiResponse.ok(null);
    }
}

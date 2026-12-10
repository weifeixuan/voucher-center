package com.example.voucher.module.system.controller;

import com.example.voucher.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final com.example.voucher.module.system.service.AuthApplicationService authApplicationService;

    public AuthController(com.example.voucher.module.system.service.AuthApplicationService authApplicationService) {
        this.authApplicationService = authApplicationService;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        var result = authApplicationService.login(request.username(), request.password());
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("accessToken", result.accessToken());
        response.put("userType", result.userType());
        response.put("realName", result.realName());
        response.put("mustChangePassword", result.mustChangePassword());
        response.put("permissions", result.permissions());
        response.put("tenantId", result.tenantId());
        return ApiResponse.ok(response);
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(JwtAuthenticationToken token) {
        var claims = token.getToken().getClaims();
        return ApiResponse.ok(Map.of(
                "userId", Long.valueOf((String) claims.get("sub")),
                "tenantId", claims.getOrDefault("tenantId", ""),
                "userType", claims.getOrDefault("userType", ""),
                "permissions", claims.getOrDefault("permissions", List.of())));
    }

}

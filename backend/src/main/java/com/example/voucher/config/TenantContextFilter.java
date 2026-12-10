package com.example.voucher.config;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.module.system.domain.TenantStatusPort;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** 从登录令牌设置租户上下文。 */
@Component
public class TenantContextFilter extends OncePerRequestFilter {

    private final TenantStatusPort tenantStatusPort;

    public TenantContextFilter(TenantStatusPort tenantStatusPort) {
        this.tenantStatusPort = tenantStatusPort;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token) {
            Object tenantId = token.getToken().getClaims().get("tenantId");
            Object userId = token.getToken().getClaims().get("sub");
            if (tenantId instanceof Number number && userId != null) {
                TenantContext.set(number.longValue(), Long.valueOf((String) userId));
                if (!tenantStatusPort.isEnabled(number.longValue())) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json");
                    response.getWriter().write(
                            "{\"code\":\"TENANT_DISABLED\",\"message\":\"租户已停用\",\"data\":null}");
                    TenantContext.clear();
                    return;
                }
            } else {
                TenantContext.set(null, userId == null ? null : Long.valueOf((String) userId));
            }
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}

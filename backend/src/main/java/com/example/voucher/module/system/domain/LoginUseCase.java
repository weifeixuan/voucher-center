package com.example.voucher.module.system.domain;

import com.example.voucher.module.auth.domain.AuthenticatedUser;
import com.example.voucher.module.auth.domain.JwtTokenIssuer;
import com.example.voucher.module.auth.domain.PasswordHasher;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import java.time.Duration;
import java.time.LocalDateTime;

/** 登录用例。 */
public class LoginUseCase {

    private static final int MAX_FAILURES = 5;
    private static final int LOCK_MINUTES = 15;

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final JwtTokenIssuer tokenIssuer;
    private final TenantStatusPort tenantStatusPort;

    public LoginUseCase(UserRepository userRepository, PasswordHasher passwordHasher,
                        JwtTokenIssuer tokenIssuer, TenantStatusPort tenantStatusPort) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
        this.tenantStatusPort = tenantStatusPort;
    }

    public LoginResult login(String username, String password) {
        UserIdentity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BizException(ErrorCode.INVALID_CREDENTIALS, "用户名或密码错误"));
        if (!user.enabled()) {
            throw new BizException(ErrorCode.INVALID_CREDENTIALS, "用户名或密码错误");
        }
        if (user.lockedNow()) {
            throw new BizException(ErrorCode.ACCOUNT_LOCKED, "账号已临时锁定");
        }
        if (!passwordHasher.matches(password, user.passwordHash())) {
            LocalDateTime lockEnd = user.loginFailCount() + 1 >= MAX_FAILURES
                    ? LocalDateTime.now().plusMinutes(LOCK_MINUTES) : null;
            userRepository.recordLoginFailure(user.tenantId(), user.userId(), lockEnd);
            throw new BizException(ErrorCode.INVALID_CREDENTIALS, "用户名或密码错误");
        }
        if (!tenantStatusPort.isEnabled(user.tenantId())) {
            throw new BizException(ErrorCode.TENANT_DISABLED, "租户已停用");
        }
        userRepository.recordLoginSuccess(user.tenantId(), user.userId());
        AuthenticatedUser authenticated = new AuthenticatedUser(user.userId(), user.tenantId(),
                user.username(), user.realName(), user.userType(), user.permissions());
        return new LoginResult(tokenIssuer.issue(authenticated, Duration.ofHours(8)),
                user.userType(), user.realName(), user.mustChangePassword(), user.permissions(),
                user.tenantId());
    }

}

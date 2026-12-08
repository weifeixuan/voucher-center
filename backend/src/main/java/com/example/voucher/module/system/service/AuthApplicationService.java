package com.example.voucher.module.system.service;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.auth.domain.PasswordHasher;
import com.example.voucher.module.system.domain.LoginResult;
import com.example.voucher.module.system.domain.LoginUseCase;
import com.example.voucher.module.system.domain.UserRepository;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 认证应用服务。 */
@Service
public class AuthApplicationService {

    private final LoginUseCase loginUseCase;
    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public AuthApplicationService(LoginUseCase loginUseCase, UserRepository userRepository,
                                  PasswordHasher passwordHasher) {
        this.loginUseCase = loginUseCase;
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    @Transactional
    public LoginResult login(String username, String password) {
        return loginUseCase.login(username, password);
    }

    @Transactional
    public void changeOwnPassword(JwtAuthenticationToken token, String oldPassword,
                                  String newPassword) {
        Long userId = Long.valueOf((String) token.getToken().getClaims().get("sub"));
        var identity = userRepository.findByUsername(token.getName())
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND, "用户不存在"));
        if (!passwordHasher.matches(oldPassword, identity.passwordHash())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "原密码不正确");
        }
        userRepository.changePassword(identity.tenantId(), userId,
                passwordHasher.hash(newPassword));
    }
}

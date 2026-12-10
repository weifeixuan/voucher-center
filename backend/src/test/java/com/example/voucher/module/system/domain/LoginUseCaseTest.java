package com.example.voucher.module.system.domain;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.auth.domain.JwtTokenIssuer;
import com.example.voucher.module.auth.domain.PasswordHasher;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LoginUseCaseTest {

    @Test
    void disabledTenantCannotLogin() {
        UserRepository userRepository = mock(UserRepository.class);
        PasswordHasher passwordHasher = mock(PasswordHasher.class);
        TenantStatusPort tenantStatusPort = mock(TenantStatusPort.class);
        UserIdentity user = new UserIdentity(1L, "operator", "hash", "操作员", "TENANT",
                "ENABLED", 2L, 0, null, false, List.of("event:view"));
        when(userRepository.findByUsername("operator")).thenReturn(Optional.of(user));
        when(passwordHasher.matches("password", "hash")).thenReturn(true);
        when(tenantStatusPort.isEnabled(1L)).thenReturn(false);
        LoginUseCase useCase = new LoginUseCase(userRepository, passwordHasher,
                mock(JwtTokenIssuer.class), tenantStatusPort);

        assertThatThrownBy(() -> useCase.login("operator", "password"))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.TENANT_DISABLED));
    }
}

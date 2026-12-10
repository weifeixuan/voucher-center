package com.example.voucher.module.tenant.service;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.auth.domain.PasswordHasher;
import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.domain.UserRepository;
import com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class TenantProvisionApplicationServiceTest {

    @Test
    void invalidTenantStatusIsRejected() {
        TenantProvisionApplicationService service = new TenantProvisionApplicationService(
                mock(TenantMapper.class), mock(RoleRepository.class),
                mock(UserRepository.class), mock(PasswordHasher.class));

        assertThatThrownBy(() -> service.updateStatus(1L, "UNKNOWN"))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }
}

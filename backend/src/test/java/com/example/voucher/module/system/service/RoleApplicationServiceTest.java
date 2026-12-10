package com.example.voucher.module.system.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.domain.RoleSummary;
import com.example.voucher.module.system.infrastructure.mapper.SysRoleMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoleApplicationServiceTest {

    private RoleRepository roleRepository;
    private RoleApplicationService service;

    @BeforeEach
    void setUp() {
        TenantContext.set(1L, 9L);
        roleRepository = mock(RoleRepository.class);
        service = new RoleApplicationService(mock(SysRoleMapper.class), roleRepository);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void tenantRoleCannotReceivePlatformPermission() {
        assertThatThrownBy(() -> service.replacePermissions(5L, List.of("platform:tenant:manage")))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }

    @Test
    void builtInRolePermissionsAreImmutable() {
        when(roleRepository.findById(1L, 5L)).thenReturn(Optional.of(
                new RoleSummary(5L, 1L, "TENANT_ADMIN", "租户管理员", null, true)));

        assertThatThrownBy(() -> service.replacePermissions(5L, List.of("book:view")))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.INVALID_STATE));
    }
}

package com.example.voucher.module.system.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.module.auth.domain.PasswordHasher;
import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.domain.UserRepository;
import com.example.voucher.module.system.infrastructure.entity.SysUserRow;
import com.example.voucher.module.system.infrastructure.entity.UserRoleRow;
import com.example.voucher.module.system.infrastructure.mapper.SysRoleMapper;
import com.example.voucher.module.system.infrastructure.mapper.SysUserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserApplicationServiceTest {

    @BeforeEach
    void setUp() {
        TenantContext.set(1L, 9L);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void listMapsRolesByUserId() {
        SysUserMapper userMapper = mock(SysUserMapper.class);
        SysRoleMapper roleMapper = mock(SysRoleMapper.class);
        SysUserRow user = new SysUserRow();
        user.setId(2L);
        user.setUsername("operator");
        user.setRealName("操作员");
        user.setStatus("ENABLED");
        user.setMustChangePwd(false);
        when(userMapper.findPage(1L, null, null, null, 0, 20)).thenReturn(List.of(user));
        when(userMapper.countPage(1L, null, null, null)).thenReturn(1L);
        UserRoleRow relation = new UserRoleRow();
        relation.setUserId(2L);
        relation.setRoleId(1L);
        relation.setRoleCode("TENANT_ADMIN");
        relation.setRoleName("租户管理员");
        when(roleMapper.findUserRolesByUserIds(1L, List.of(2L))).thenReturn(List.of(relation));
        UserApplicationService service = new UserApplicationService(userMapper, roleMapper,
                mock(UserRepository.class), mock(RoleRepository.class),
                mock(PasswordHasher.class));

        var result = service.list(null, null, null, 1, 20);

        assertThat(result.items()).singleElement().satisfies(item -> {
            assertThat(item.username()).isEqualTo("operator");
            assertThat(item.roles()).singleElement()
                    .satisfies(role -> assertThat(role.roleCode()).isEqualTo("TENANT_ADMIN"));
        });
    }
}

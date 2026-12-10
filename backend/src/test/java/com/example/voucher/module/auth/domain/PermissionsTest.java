package com.example.voucher.module.auth.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PermissionsTest {

    @Test
    void tenantRolesCannotReceivePlatformPermission() {
        assertThat(Permissions.isTenantAssignable(Permissions.PLATFORM_TENANT_MANAGE)).isFalse();
        assertThat(Permissions.isTenantAssignable(Permissions.ACCOUNT_VIEW)).isTrue();
        assertThat(Permissions.isTenantAssignable("unknown:permission")).isFalse();
    }
}

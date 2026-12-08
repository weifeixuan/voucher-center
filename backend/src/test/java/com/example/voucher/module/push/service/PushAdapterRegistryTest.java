package com.example.voucher.module.push.service;

import com.example.voucher.common.enums.TargetSystem;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.push.domain.PushResult;
import com.example.voucher.module.push.domain.VoucherPushAdapter;
import com.example.voucher.module.push.domain.VoucherPushRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 适配器注册表的单元测试。
 */
class PushAdapterRegistryTest {

    @Test
    void adapterResolvedByPlatform() {
        VoucherPushAdapter mockAdapter = new StubAdapter(TargetSystem.MOCK);
        VoucherPushAdapter kingdeeAdapter = new StubAdapter(TargetSystem.KINGDEE_K3);
        PushAdapterRegistry registry = new PushAdapterRegistry(List.of(mockAdapter, kingdeeAdapter));

        assertThat(registry.get(TargetSystem.MOCK)).isSameAs(mockAdapter);
        assertThat(registry.get(TargetSystem.KINGDEE_K3)).isSameAs(kingdeeAdapter);
    }

    @Test
    void unsupportedPlatformThrowsBizException() {
        PushAdapterRegistry registry = new PushAdapterRegistry(List.of(new StubAdapter(TargetSystem.MOCK)));

        assertThatThrownBy(() -> registry.get(TargetSystem.YONYOU_NC))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).errorCode())
                .isEqualTo(ErrorCode.PLATFORM_NOT_SUPPORTED);
    }

    /** 测试用的空实现 */
    private record StubAdapter(TargetSystem platform) implements VoucherPushAdapter {
        @Override
        public PushResult push(VoucherPushRequest request) {
            return PushResult.ok(request.voucherNo(), "stub");
        }
    }
}

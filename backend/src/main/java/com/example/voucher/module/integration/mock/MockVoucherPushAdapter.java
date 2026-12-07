package com.example.voucher.module.integration.mock;

import com.example.voucher.common.enums.TargetSystem;
import com.example.voucher.module.push.infrastructure.client.PushResult;
import com.example.voucher.module.push.infrastructure.client.VoucherPushAdapter;
import com.example.voucher.module.push.infrastructure.client.VoucherPushRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 模拟下游适配器。不调用任何真实系统，只把凭证内容写入日志并返回成功。
 *
 * <p>用途：在没有金蝶、用友环境的开发和测试环境里，把“生成凭证 → 推送 → 记录结果”的流程完整跑通。
 * 生产环境不允许有账套使用它，由 {@code DownstreamConfigValidator} 在启动时检查。
 */
@Component
public class MockVoucherPushAdapter implements VoucherPushAdapter {

    private static final Logger log = LoggerFactory.getLogger(MockVoucherPushAdapter.class);

    @Override
    public TargetSystem platform() {
        return TargetSystem.MOCK;
    }

    @Override
    public PushResult push(VoucherPushRequest request) {
        log.info("[模拟下游] 收到凭证：账套 {}，凭证号 {}，记账日期 {}，分录 {} 条，借方合计 {}，贷方合计 {}",
                request.bookCode(), request.voucherNo(), request.postingDate(),
                request.entries() == null ? 0 : request.entries().size(),
                request.totalDebit(), request.totalCredit());
        // 模拟下游返回的凭证标识，方便在页面上对照
        return PushResult.ok(request.voucherNo(), "MOCK-" + request.requestNo());
    }
}

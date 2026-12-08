package com.example.voucher.module.push.infrastructure;

import com.example.voucher.common.enums.TargetSystem;
import com.example.voucher.module.push.domain.PushGatewayPort;
import com.example.voucher.module.push.domain.PushResult;
import com.example.voucher.module.push.domain.VoucherPushRequest;
import com.example.voucher.module.push.service.PushAdapterRegistry;
import org.springframework.stereotype.Component;

/** 按平台选择下游适配器。 */
@Component
public class PushGatewayAdapter implements PushGatewayPort {

    private final PushAdapterRegistry registry;

    public PushGatewayAdapter(PushAdapterRegistry registry) {
        this.registry = registry;
    }

    @Override
    public PushResult push(TargetSystem platform, VoucherPushRequest request) {
        return registry.get(platform).push(request);
    }
}

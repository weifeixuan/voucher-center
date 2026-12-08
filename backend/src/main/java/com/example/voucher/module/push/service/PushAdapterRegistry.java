package com.example.voucher.module.push.service;

import com.example.voucher.common.enums.TargetSystem;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.push.domain.VoucherPushAdapter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 适配器注册表。按账套的下游平台类型取出对应的适配器。
 *
 * <p>Spring 会把所有 {@link VoucherPushAdapter} 的实现自动传入构造方法，不需要逐个登记。
 */
@Component
public class PushAdapterRegistry {

    private final Map<TargetSystem, VoucherPushAdapter> adapters;

    public PushAdapterRegistry(List<VoucherPushAdapter> adapterList) {
        this.adapters = adapterList.stream()
                .collect(Collectors.toMap(VoucherPushAdapter::platform, Function.identity()));
    }

    /** 取出指定平台的适配器；没有对应的实现时抛出业务异常 */
    public VoucherPushAdapter get(TargetSystem platform) {
        VoucherPushAdapter adapter = adapters.get(platform);
        if (adapter == null) {
            throw new BizException(ErrorCode.PLATFORM_NOT_SUPPORTED,
                    "没有适用于平台 " + platform + " 的下游适配器");
        }
        return adapter;
    }
}

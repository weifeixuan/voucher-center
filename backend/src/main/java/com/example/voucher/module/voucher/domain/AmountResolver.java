package com.example.voucher.module.voucher.domain;

import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.RuleDefinition;

/** 一种金额来源的解析器。 */
public interface AmountResolver {

    AmountSourceType type();

    AmountResolution resolve(RuleDefinition rule, AmountContext context);
}

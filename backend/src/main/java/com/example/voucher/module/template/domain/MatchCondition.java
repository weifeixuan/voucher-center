package com.example.voucher.module.template.domain;

import java.util.Set;

/**
 * 模板的一个匹配条件：某个维度必须取到指定值之一。
 *
 * @param dimensionCode 维度编码，如 PRODUCT
 * @param allowedValues 允许的维度值编码
 */
public record MatchCondition(String dimensionCode, Set<String> allowedValues) {

    public MatchCondition {
        allowedValues = allowedValues == null ? Set.of() : Set.copyOf(allowedValues);
    }
}

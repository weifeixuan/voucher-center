package com.example.voucher.module.template.domain;

import com.example.voucher.common.enums.EntrySide;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 一条分录规则。
 *
 * @param ruleCode           规则编码
 * @param lineNo             行号
 * @param side               借贷方向
 * @param subjectSourceType  科目来源
 * @param accountCode        固定科目编码
 * @param routeDimensionCode 路由维度编码
 * @param amountSourceType   金额来源
 * @param amountItemCode     金额项编码
 * @param ratio              比例
 * @param fixedAmount        固定金额
 * @param skipIfZero         金额为 0 时是否跳过
 * @param summary            分录摘要
 * @param assistMapping      辅助核算映射：辅助核算类型 → 维度编码
 */
public record RuleDefinition(String ruleCode, int lineNo, EntrySide side,
                             SubjectSourceType subjectSourceType, String accountCode, String routeDimensionCode,
                             AmountSourceType amountSourceType, String amountItemCode,
                             BigDecimal ratio, BigDecimal fixedAmount, boolean skipIfZero, String summary,
                             Map<String, String> assistMapping) {

    public RuleDefinition {
        assistMapping = assistMapping == null ? Map.of() : Map.copyOf(assistMapping);
    }
}

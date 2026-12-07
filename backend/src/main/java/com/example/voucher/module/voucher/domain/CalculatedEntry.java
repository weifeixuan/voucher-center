package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;

import java.math.BigDecimal;
import java.util.List;

/**
 * 计算后的一条分录。
 *
 * @param lineNo      行号
 * @param side        借贷方向
 * @param accountCode 科目编码
 * @param accountName 科目名称
 * @param amount      金额
 * @param ruleCode    生成该行的规则编码
 * @param summary     分录摘要
 * @param assists     辅助核算
 */
public record CalculatedEntry(int lineNo, EntrySide side, String accountCode, String accountName,
                              BigDecimal amount, String ruleCode, String summary, List<Assist> assists) {

    public CalculatedEntry {
        assists = assists == null ? List.of() : List.copyOf(assists);
    }
}

package com.example.voucher.module.voucher.domain;

import java.math.BigDecimal;
import java.util.List;

/**
 * 分录计算结果。
 *
 * @param entries     计算出的分录
 * @param totalDebit  借方合计
 * @param totalCredit 贷方合计
 * @param error       失败原因
 */
public record CalculationResult(List<CalculatedEntry> entries, BigDecimal totalDebit, BigDecimal totalCredit,
                                CalculationError error) {

    public CalculationResult {
        entries = entries == null ? List.of() : List.copyOf(entries);
        if (error != null && !entries.isEmpty()) {
            throw new IllegalArgumentException("失败时不能带分录");
        }
        if (error == null && (totalDebit == null || totalCredit == null)) {
            throw new IllegalArgumentException("成功时必须带借贷合计");
        }
    }

    public static CalculationResult success(List<CalculatedEntry> entries, BigDecimal totalDebit,
                                            BigDecimal totalCredit) {
        return new CalculationResult(entries, totalDebit, totalCredit, null);
    }

    public static CalculationResult failure(CalculationError error) {
        return new CalculationResult(List.of(), BigDecimal.ZERO, BigDecimal.ZERO, error);
    }
}

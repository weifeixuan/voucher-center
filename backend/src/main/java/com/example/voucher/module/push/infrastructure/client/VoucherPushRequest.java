package com.example.voucher.module.push.infrastructure.client;

import com.example.voucher.common.enums.TargetSystem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 待推送给下游的一张凭证。它是推送模块定义的入参，<b>不包含任何金蝶或用友特有的字段</b>。
 *
 * @param bookCode     账套编码，即下游系统里的账套编码
 * @param requestNo    请求编号，重试时保持不变，下游用它识别重复请求
 * @param voucherNo    本系统的内部凭证号
 * @param voucherWord  凭证字：记 / 收 / 付 / 转
 * @param postingDate  记账日期
 * @param summary      凭证头摘要
 * @param totalDebit   借方合计
 * @param totalCredit  贷方合计
 * @param entries      分录列表
 */
public record VoucherPushRequest(String bookCode, String requestNo, String voucherNo, String voucherWord,
                                 LocalDate postingDate, String summary,
                                 BigDecimal totalDebit, BigDecimal totalCredit, List<Entry> entries) {

    /**
     * 一条分录。
     *
     * @param lineNo      行号
     * @param summary     摘要
     * @param accountCode 科目编码
     * @param accountName 科目名称
     * @param side        借贷方向：DEBIT 借 / CREDIT 贷
     * @param amount      金额，红字分录为负数，其余为正数
     * @param assists     辅助核算，每项含类型、编码、名称
     */
    public record Entry(int lineNo, String summary, String accountCode, String accountName,
                        String side, BigDecimal amount, List<Assist> assists) {
    }

    /**
     * 一项辅助核算。
     */
    public record Assist(String type, String code, String name) {
    }
}

package com.example.voucher.module.voucher.domain;

import java.util.List;

/** 凭证平衡校验：借贷合计相等，且分录不少于两条。 */
public interface BalanceChecker {

    BalanceResult check(List<BalanceLine> lines);
}

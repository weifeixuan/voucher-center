package com.example.voucher.module.voucher.infrastructure;

import com.example.voucher.module.account.infrastructure.entity.AcctAccountRow;
import com.example.voucher.module.account.infrastructure.entity.AcctAccountRouteRow;
import com.example.voucher.module.account.infrastructure.mapper.AccountMapper;
import com.example.voucher.module.voucher.domain.AccountReference;
import com.example.voucher.module.voucher.domain.SubjectResolver;

import java.util.Optional;

/**
 * 科目解析端口的数据库实现。按租户和账套读取科目清单与科目路由。
 */
public final class DbSubjectResolver implements SubjectResolver {

    private final AccountMapper accountMapper;
    private final long tenantId;
    private final long bookId;

    public DbSubjectResolver(AccountMapper accountMapper, long tenantId, long bookId) {
        this.accountMapper = accountMapper;
        this.tenantId = tenantId;
        this.bookId = bookId;
    }

    @Override
    public Optional<AccountReference> resolveFixed(String accountCode) {
        AcctAccountRow account = accountMapper.findAccount(tenantId, bookId, accountCode);
        return account == null
                ? Optional.empty()
                : Optional.of(new AccountReference(account.getAccountCode(), account.getAccountName()));
    }

    @Override
    public Optional<AccountReference> resolveRoute(String dimensionCode, String dimensionValueCode) {
        AcctAccountRouteRow route = accountMapper.findRoute(tenantId, bookId,
                dimensionCode, dimensionValueCode);
        if (route == null) {
            return Optional.empty();
        }
        AcctAccountRow account = accountMapper.findAccount(tenantId, bookId, route.getAccountCode());
        return account == null
                ? Optional.empty()
                : Optional.of(new AccountReference(account.getAccountCode(), account.getAccountName()));
    }
}

package com.example.voucher.module.template.infrastructure;

import com.example.voucher.module.account.infrastructure.mapper.AccountMapper;
import com.example.voucher.module.template.domain.TemplateAccountLookupPort;
import org.springframework.stereotype.Component;

/** 用科目清单表实现模板科目校验。 */
@Component
public class TemplateAccountLookupAdapter implements TemplateAccountLookupPort {

    private final AccountMapper accountMapper;

    public TemplateAccountLookupAdapter(AccountMapper accountMapper) {
        this.accountMapper = accountMapper;
    }

    @Override
    public boolean exists(Long tenantId, Long bookId, String accountCode) {
        return accountMapper.findAccount(tenantId, bookId, accountCode) != null;
    }
}

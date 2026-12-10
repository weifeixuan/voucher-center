package com.example.voucher.module.account.infrastructure;

import com.example.voucher.module.account.domain.AccountReferenceCheckPort;
import com.example.voucher.module.template.infrastructure.mapper.TemplateMapper;
import org.springframework.stereotype.Component;

/** 用模板规则表实现科目引用检查。 */
@Component
public class TemplateAccountReferenceAdapter implements AccountReferenceCheckPort {

    private final TemplateMapper templateMapper;

    public TemplateAccountReferenceAdapter(TemplateMapper templateMapper) {
        this.templateMapper = templateMapper;
    }

    @Override
    public boolean isReferencedByTemplate(Long tenantId, Long bookId, String accountCode) {
        return templateMapper.countRulesByAccount(tenantId, bookId, accountCode) > 0;
    }
}

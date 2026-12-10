package com.example.voucher.module.account.domain;

/** 检查科目是否被模板引用。 */
public interface AccountReferenceCheckPort {

    boolean isReferencedByTemplate(Long tenantId, Long bookId, String accountCode);
}

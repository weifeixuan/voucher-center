package com.example.voucher.module.template.domain;

/** 校验模板固定科目是否属于目标账套。 */
public interface TemplateAccountLookupPort {

    boolean exists(Long tenantId, Long bookId, String accountCode);
}

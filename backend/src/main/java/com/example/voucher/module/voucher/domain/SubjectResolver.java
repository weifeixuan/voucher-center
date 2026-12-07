package com.example.voucher.module.voucher.domain;

import java.util.Optional;

/** 科目解析端口：固定科目和按维度路由的科目。 */
public interface SubjectResolver {

    Optional<AccountReference> resolveFixed(String accountCode);

    Optional<AccountReference> resolveRoute(String dimensionCode, String dimensionValueCode);
}

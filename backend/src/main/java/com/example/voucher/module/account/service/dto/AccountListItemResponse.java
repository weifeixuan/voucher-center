package com.example.voucher.module.account.service.dto;

/** 科目列表项。 */
public record AccountListItemResponse(
        Long id,
        String accountCode,
        String accountName,
        String parentCode,
        String assistRequired) {
}

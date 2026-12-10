package com.example.voucher.module.tenant.service.dto;

/** 账套列表项。 */
public record BookListItemResponse(
        Long id,
        String bookCode,
        String bookName,
        String targetSystem,
        String targetSystemDesc,
        String status) {
}

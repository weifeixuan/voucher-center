package com.example.voucher.module.account.service.dto;

/** 科目路由列表项。 */
public record AccountRouteListItemResponse(
        Long id,
        String routeDimCode,
        String dimValueCode,
        String accountCode) {
}

package com.example.voucher.module.tenant.service.dto;

import java.util.List;

/** 账套配置可用选项。 */
public record BookMetadataResponse(List<Option> targetSystems, List<BookOption> books) {

    public record Option(String code, String desc) {
    }

    public record BookOption(Long id, String bookCode, String bookName) {
    }
}

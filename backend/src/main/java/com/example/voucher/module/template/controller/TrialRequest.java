package com.example.voucher.module.template.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** 模板试算请求体。 */
public record TrialRequest(@NotNull Long bookId, @NotNull LocalDate bizDate,
                           @NotEmpty Map<String, BigDecimal> amounts,
                           @NotEmpty @Valid List<DimensionRequest> dimensions) {

    public record DimensionRequest(@NotBlank String code, @NotBlank String valueCode,
                                   @NotBlank String valueName) {
    }
}

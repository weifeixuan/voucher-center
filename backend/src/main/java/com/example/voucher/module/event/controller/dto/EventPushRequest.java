package com.example.voucher.module.event.controller.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** 上游推送事件的请求体。 */
public record EventPushRequest(
        @NotBlank String tenantCode,
        @NotBlank String sourceSystem,
        @NotBlank @Size(max = 64) String sourceEventNo,
        @NotBlank String bizModel,
        @NotBlank String eventType,
        @NotBlank String bookCode,
        @NotNull LocalDate bizDate,
        @Size(max = 50) String docType,
        @Size(max = 64) String docNo,
        String refEventNo,
        @NotEmpty @Size(max = 50) @Valid List<AmountRequest> amounts,
        @Size(max = 100) @Valid List<DimensionRequest> dimensions) {

    public record AmountRequest(
            @NotBlank @Size(max = 32) String item,
            @NotNull @DecimalMin("0.00") @Digits(integer = 18, fraction = 2) BigDecimal amount) {
    }

    public record DimensionRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 64) String valueCode,
            @NotBlank @Size(max = 200) String valueName) {
    }
}

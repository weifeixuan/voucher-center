package com.example.voucher.module.template.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.module.template.domain.DimensionValue;
import com.example.voucher.module.template.service.TrialApplicationService;
import com.example.voucher.module.template.service.dto.TrialResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/templates/{id}/trial")
public class TrialController {

    private final TrialApplicationService trialApplicationService;

    public TrialController(TrialApplicationService trialApplicationService) {
        this.trialApplicationService = trialApplicationService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_template:manage')")
    public ApiResponse<TrialResponse> trial(@PathVariable Long id,
                                            @Valid @RequestBody TrialRequest request) {
        Map<String, DimensionValue> dimensions = request.dimensions().stream()
                .collect(java.util.stream.Collectors.toMap(TrialRequest.DimensionRequest::code,
                        dimension -> new DimensionValue(dimension.valueCode(),
                                dimension.valueName())));
        return ApiResponse.ok(trialApplicationService.trial(id, request.bookId(),
                request.bizDate(), request.amounts(), dimensions));
    }
}

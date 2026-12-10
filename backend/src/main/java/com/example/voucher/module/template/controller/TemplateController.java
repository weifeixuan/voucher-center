package com.example.voucher.module.template.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.module.template.service.TemplateApplicationService;
import com.example.voucher.module.template.service.dto.TemplateCreatedResponse;
import com.example.voucher.module.template.service.dto.TemplateDetailResponse;
import com.example.voucher.module.template.service.dto.TemplateDraftCommand;
import com.example.voucher.module.template.service.dto.TemplateListItemResponse;
import com.example.voucher.module.template.service.dto.TemplateRuleCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/templates")
public class TemplateController {

    private final TemplateApplicationService templateApplicationService;

    public TemplateController(TemplateApplicationService templateApplicationService) {
        this.templateApplicationService = templateApplicationService;
    }

    public record RuleInput(@NotBlank String ruleCode, @NotNull Integer lineNo,
                            @NotBlank String side, @NotBlank String subjectSourceType,
                            String accountCode, String routeDimCode,
                            @NotBlank String amountSourceType, String amountItemCode,
                            BigDecimal ratio, BigDecimal fixedAmount, Object assistMapping,
                            String summaryTemplate, Boolean skipIfZero) {
    }

    public record SaveTemplateRequest(@NotBlank String templateCode, @NotBlank String templateName,
                                      @NotBlank String bizModelCode, @NotBlank String eventTypeCode,
                                      Long acctBookId, @NotBlank String voucherWord,
                                      Object matchConditions, Integer priority,
                                      String summaryTemplate,
                                      @NotEmpty @Valid List<RuleInput> rules) {
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_template:view')")
    public ApiResponse<PageResult<TemplateListItemResponse>> list(
            @RequestParam(required = false) String templateCode,
            @RequestParam(required = false) String templateName,
            @RequestParam(required = false) String bizModelCode,
            @RequestParam(required = false) String eventTypeCode,
            @RequestParam(required = false) Long acctBookId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(templateApplicationService.list(templateCode, templateName,
                bizModelCode, eventTypeCode, acctBookId, status, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_template:view')")
    public ApiResponse<TemplateDetailResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(templateApplicationService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_template:manage')")
    public ApiResponse<TemplateCreatedResponse> create(
            @Valid @RequestBody SaveTemplateRequest request) {
        return ApiResponse.ok(templateApplicationService.createDraft(command(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_template:manage')")
    public ApiResponse<Void> update(@PathVariable Long id,
                                    @Valid @RequestBody SaveTemplateRequest request) {
        templateApplicationService.updateDraft(id, command(request));
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('SCOPE_template:publish')")
    public ApiResponse<Void> publish(@PathVariable Long id) {
        templateApplicationService.publish(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/disable")
    @PreAuthorize("hasAuthority('SCOPE_template:publish')")
    public ApiResponse<Void> disable(@PathVariable Long id) {
        templateApplicationService.disable(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/new-version")
    @PreAuthorize("hasAuthority('SCOPE_template:manage')")
    public ApiResponse<TemplateCreatedResponse> newVersion(@PathVariable Long id) {
        return ApiResponse.ok(templateApplicationService.newVersion(id));
    }

    private TemplateDraftCommand command(SaveTemplateRequest request) {
        return new TemplateDraftCommand(request.templateCode(), request.templateName(),
                request.bizModelCode(), request.eventTypeCode(), request.acctBookId(),
                request.voucherWord(), request.matchConditions(), request.priority(),
                request.summaryTemplate(), request.rules().stream()
                .map(rule -> new TemplateRuleCommand(rule.ruleCode(), rule.lineNo(), rule.side(),
                        rule.subjectSourceType(), rule.accountCode(), rule.routeDimCode(),
                        rule.amountSourceType(), rule.amountItemCode(), rule.ratio(),
                        rule.fixedAmount(), rule.assistMapping(), rule.summaryTemplate(),
                        rule.skipIfZero()))
                .toList());
    }
}

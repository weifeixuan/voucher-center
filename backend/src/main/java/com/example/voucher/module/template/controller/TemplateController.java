package com.example.voucher.module.template.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.module.template.service.TemplateApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/templates")
public class TemplateController {

    private final TemplateApplicationService templateApplicationService;

    public TemplateController(TemplateApplicationService templateApplicationService) {
        this.templateApplicationService = templateApplicationService;
    }

    public record SaveTemplateRequest(@NotBlank String templateCode, @NotBlank String templateName,
                                      @NotBlank String bizModelCode, @NotBlank String eventTypeCode,
                                      Long acctBookId, @NotBlank String voucherWord,
                                      Object matchConditions, Integer priority,
                                      String summaryTemplate,
                                      @NotEmpty @Valid List<Map<String, Object>> rules) {
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_template:manage')")
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(templateApplicationService.list());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_template:manage')")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.ok(templateApplicationService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_template:manage')")
    public ApiResponse<Map<String, Object>> create(@RequestBody SaveTemplateRequest request) {
        Map<String, Object> template = new LinkedHashMap<>();
        template.put("templateCode", request.templateCode());
        template.put("templateName", request.templateName());
        template.put("bizModelCode", request.bizModelCode());
        template.put("eventTypeCode", request.eventTypeCode());
        template.put("acctBookId", request.acctBookId());
        template.put("voucherWord", request.voucherWord());
        template.put("matchConditions", request.matchConditions());
        template.put("priority", request.priority() == null ? 0 : request.priority());
        template.put("summaryTemplate", request.summaryTemplate());
        Long templateId = templateApplicationService.createDraft(template, request.rules());
        return ApiResponse.ok(Map.of("templateId", templateId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_template:manage')")
    public ApiResponse<Void> update(@PathVariable Long id,
                                    @RequestBody SaveTemplateRequest request) {
        Map<String, Object> template = new LinkedHashMap<>();
        template.put("templateName", request.templateName());
        template.put("bizModelCode", request.bizModelCode());
        template.put("eventTypeCode", request.eventTypeCode());
        template.put("voucherWord", request.voucherWord());
        template.put("matchConditions", request.matchConditions());
        template.put("priority", request.priority() == null ? 0 : request.priority());
        template.put("summaryTemplate", request.summaryTemplate());
        templateApplicationService.updateDraft(id, template, request.rules());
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
    public ApiResponse<Map<String, Object>> newVersion(@PathVariable Long id) {
        return ApiResponse.ok(Map.of("templateId", templateApplicationService.newVersion(id)));
    }
}

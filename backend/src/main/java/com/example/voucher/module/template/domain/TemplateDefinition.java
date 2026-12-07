package com.example.voucher.module.template.domain;

import java.util.List;

/**
 * 生成凭证所需的模板定义。
 *
 * @param templateId      模板编号
 * @param voucherWord     凭证字
 * @param summaryTemplate 凭证头摘要
 * @param rules           分录规则
 */
public record TemplateDefinition(Long templateId, String voucherWord, String summaryTemplate,
                                 List<RuleDefinition> rules) {

    public TemplateDefinition {
        rules = rules == null ? List.of() : List.copyOf(rules);
    }
}

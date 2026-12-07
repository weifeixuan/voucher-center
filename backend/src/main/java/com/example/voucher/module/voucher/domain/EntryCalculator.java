package com.example.voucher.module.voucher.domain;

import com.example.voucher.module.template.domain.TemplateDefinition;

/** 按模板规则把事件计算成分录。 */
public interface EntryCalculator {

    CalculationResult calculate(EntryCalculationInput input, TemplateDefinition template,
                                SubjectResolver subjectResolver);
}

package com.example.voucher.module.template.domain;

import java.util.List;

/** 按事件和候选模板做匹配。 */
public interface TemplateMatcher {

    MatchResult match(TemplateMatchInput input, List<TemplateCandidate> candidates);
}

package com.example.voucher.module.template.domain;

import java.util.List;

/** 默认的模板匹配实现。 */
public final class DefaultTemplateMatcher implements TemplateMatcher {

    @Override
    public MatchResult match(TemplateMatchInput input, List<TemplateCandidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return MatchResult.none();
        }
        List<TemplateCandidate> matched = candidates.stream()
                .filter(candidate -> candidate.matches(input))
                .toList();
        if (matched.isEmpty()) {
            return MatchResult.none();
        }
        int highestPriority = matched.stream()
                .mapToInt(TemplateCandidate::priority)
                .max()
                .orElseThrow();
        List<TemplateCandidate> topPriority = matched.stream()
                .filter(candidate -> candidate.priority() == highestPriority)
                .toList();
        if (topPriority.size() > 1) {
            return MatchResult.conflict();
        }
        return MatchResult.matched(topPriority.get(0));
    }
}

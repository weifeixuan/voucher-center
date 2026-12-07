package com.example.voucher.module.template.domain;

/**
 * 模板匹配结果。
 *
 * @param status   匹配状态
 * @param template 命中的模板；未匹配或冲突时为空
 */
public record MatchResult(MatchStatus status, TemplateCandidate template) {

    public MatchResult {
        if (status == MatchStatus.MATCHED && template == null) {
            throw new IllegalArgumentException("命中时必须带模板");
        }
        if (status != MatchStatus.MATCHED && template != null) {
            throw new IllegalArgumentException("未命中或冲突时不能带模板");
        }
    }

    public static MatchResult matched(TemplateCandidate template) {
        return new MatchResult(MatchStatus.MATCHED, template);
    }

    public static MatchResult none() {
        return new MatchResult(MatchStatus.NONE, null);
    }

    public static MatchResult conflict() {
        return new MatchResult(MatchStatus.CONFLICT, null);
    }
}

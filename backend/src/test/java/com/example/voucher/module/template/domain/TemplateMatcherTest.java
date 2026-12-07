package com.example.voucher.module.template.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateMatcherTest {

    private final TemplateMatcher matcher = new DefaultTemplateMatcher();

    @Test
    void 没有候选模板时返回未匹配() {
        MatchResult result = matcher.match(event("LOAN", "DISBURSED", 1L, Map.of()), List.of());

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void 业务模型和事件类型相同时命中() {
        TemplateCandidate candidate = candidate(10L, 1L, "LOAN", "DISBURSED", 0);

        MatchResult result = matcher.match(event("LOAN", "DISBURSED", 1L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.matched(candidate));
    }

    @Test
    void 跨账套模板对任意账套生效() {
        TemplateCandidate candidate = candidate(10L, null, "LOAN", "DISBURSED", 0);

        MatchResult result = matcher.match(event("LOAN", "DISBURSED", 2L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.matched(candidate));
    }

    @Test
    void 账套不匹配时不命中() {
        TemplateCandidate candidate = candidate(10L, 2L, "LOAN", "DISBURSED", 0);

        MatchResult result = matcher.match(event("LOAN", "DISBURSED", 1L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void 维度条件不满足时不命中() {
        TemplateCandidate candidate = candidate(10L, 1L, "LOAN", "DISBURSED", 0,
                condition("PRODUCT", "P01"));

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L,
                        Map.of("PRODUCT", new DimensionValue("P02", "个人消费贷"))),
                List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void 多个模板时取优先级最高的() {
        TemplateCandidate low = candidate(10L, 1L, "LOAN", "DISBURSED", 1);
        TemplateCandidate high = candidate(11L, 1L, "LOAN", "DISBURSED", 5);

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L, Map.of()), List.of(low, high));

        assertThat(result).isEqualTo(MatchResult.matched(high));
    }

    @Test
    void 最高优先级相同的模板视为冲突() {
        TemplateCandidate first = candidate(10L, 1L, "LOAN", "DISBURSED", 5);
        TemplateCandidate second = candidate(11L, 1L, "LOAN", "DISBURSED", 5);

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L, Map.of()), List.of(first, second));

        assertThat(result).isEqualTo(MatchResult.conflict());
    }

    @Test
    void 业务模型不同时不命中() {
        TemplateCandidate candidate = candidate(10L, 1L, "LEASE", "DISBURSED", 0);

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void 事件类型不同时不命中() {
        TemplateCandidate candidate = candidate(10L, 1L, "LOAN", "REPAY", 0);

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void 候选模板属于其他租户时不命中() {
        TemplateCandidate candidate = new TemplateCandidate(2L, 10L, 1L, "LOAN", "DISBURSED", List.of(), 0);

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.none());
    }

    private TemplateMatchInput event(String bizModel, String eventType, Long bookId,
                                     Map<String, DimensionValue> dimensions) {
        return new TemplateMatchInput(1L, bookId, bizModel, eventType, dimensions);
    }

    private TemplateCandidate candidate(Long id, Long bookId, String bizModel, String eventType,
                                        int priority, MatchCondition... conditions) {
        return new TemplateCandidate(1L, id, bookId, bizModel, eventType, List.of(conditions), priority);
    }

    private MatchCondition condition(String dimension, String... values) {
        return new MatchCondition(dimension, Set.of(values));
    }
}

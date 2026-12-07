package com.example.voucher.module.template.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateMatcherTest {

    private final TemplateMatcher matcher = new DefaultTemplateMatcher();

    @Test
    void noCandidatesReturnsNone() {
        MatchResult result = matcher.match(event("LOAN", "DISBURSED", 1L, Map.of()), List.of());

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void sameModelAndEventTypeMatches() {
        TemplateCandidate candidate = candidate(10L, 1L, "LOAN", "DISBURSED", 0);

        MatchResult result = matcher.match(event("LOAN", "DISBURSED", 1L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.matched(candidate));
    }

    @Test
    void crossBookTemplateMatchesAnyBook() {
        TemplateCandidate candidate = candidate(10L, null, "LOAN", "DISBURSED", 0);

        MatchResult result = matcher.match(event("LOAN", "DISBURSED", 2L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.matched(candidate));
    }

    @Test
    void bookMismatchDoesNotMatch() {
        TemplateCandidate candidate = candidate(10L, 2L, "LOAN", "DISBURSED", 0);

        MatchResult result = matcher.match(event("LOAN", "DISBURSED", 1L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void unsatisfiedDimensionConditionDoesNotMatch() {
        TemplateCandidate candidate = candidate(10L, 1L, "LOAN", "DISBURSED", 0,
                condition("PRODUCT", "P01"));

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L,
                        Map.of("PRODUCT", new DimensionValue("P02", "个人消费贷"))),
                List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void highestPriorityWins() {
        TemplateCandidate low = candidate(10L, 1L, "LOAN", "DISBURSED", 1);
        TemplateCandidate high = candidate(11L, 1L, "LOAN", "DISBURSED", 5);

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L, Map.of()), List.of(low, high));

        assertThat(result).isEqualTo(MatchResult.matched(high));
    }

    @Test
    void sameHighestPriorityIsConflict() {
        TemplateCandidate first = candidate(10L, 1L, "LOAN", "DISBURSED", 5);
        TemplateCandidate second = candidate(11L, 1L, "LOAN", "DISBURSED", 5);

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L, Map.of()), List.of(first, second));

        assertThat(result).isEqualTo(MatchResult.conflict());
    }

    @Test
    void differentModelDoesNotMatch() {
        TemplateCandidate candidate = candidate(10L, 1L, "LEASE", "DISBURSED", 0);

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void differentEventTypeDoesNotMatch() {
        TemplateCandidate candidate = candidate(10L, 1L, "LOAN", "REPAY", 0);

        MatchResult result = matcher.match(
                event("LOAN", "DISBURSED", 1L, Map.of()), List.of(candidate));

        assertThat(result).isEqualTo(MatchResult.none());
    }

    @Test
    void otherTenantCandidateDoesNotMatch() {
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

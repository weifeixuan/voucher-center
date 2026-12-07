package com.example.voucher.module.template.domain;

import java.util.List;
import java.util.Objects;

/**
 * 参与匹配的候选模板。
 *
 * @param tenantId      所属租户
 * @param templateId    模板编号
 * @param bookId        适用账套；为空表示适用租户下所有账套
 * @param bizModelCode  业务模型编码
 * @param eventTypeCode 事件类型编码
 * @param conditions    匹配条件，全部满足才算命中
 * @param priority      优先级，数值大者优先
 */
public record TemplateCandidate(Long tenantId, Long templateId, Long bookId, String bizModelCode,
                                String eventTypeCode, List<MatchCondition> conditions, int priority) {

    public TemplateCandidate {
        conditions = conditions == null ? List.of() : List.copyOf(conditions);
    }

    /** 这个候选模板是否匹配给定的事件快照。 */
    public boolean matches(TemplateMatchInput input) {
        if (!Objects.equals(tenantId, input.tenantId())
                || !Objects.equals(bizModelCode, input.bizModelCode())
                || !Objects.equals(eventTypeCode, input.eventTypeCode())) {
            return false;
        }
        if (bookId != null && !Objects.equals(bookId, input.bookId())) {
            return false;
        }
        return conditions.stream().allMatch(condition -> {
            DimensionValue value = input.dimensionValues().get(condition.dimensionCode());
            return value != null && condition.allowedValues().contains(value.code());
        });
    }
}

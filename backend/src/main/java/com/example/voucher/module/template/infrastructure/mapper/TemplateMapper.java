package com.example.voucher.module.template.infrastructure.mapper;

import com.example.voucher.module.template.infrastructure.entity.VchTemplateRow;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRuleRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TemplateMapper {

    List<VchTemplateRow> findPublishedCandidates(@Param("tenantId") Long tenantId,
                                                 @Param("bookId") Long bookId,
                                                 @Param("bizModel") String bizModel,
                                                 @Param("eventType") String eventType);

    List<VchTemplateRuleRow> findRules(@Param("templateId") Long templateId);
}

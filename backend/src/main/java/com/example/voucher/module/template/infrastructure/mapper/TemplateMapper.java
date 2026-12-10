package com.example.voucher.module.template.infrastructure.mapper;

import com.example.voucher.module.template.infrastructure.entity.VchTemplateRow;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRuleRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface TemplateMapper {

    List<VchTemplateRow> findPublishedCandidates(@Param("tenantId") Long tenantId,
                                                 @Param("bookId") Long bookId,
                                                 @Param("bizModel") String bizModel,
                                                 @Param("eventType") String eventType);

    List<VchTemplateRow> findPublishedByTenant(@Param("tenantId") Long tenantId);

    List<VchTemplateRuleRow> findRules(@Param("templateId") Long templateId);

    List<VchTemplateRow> findByTenant(@Param("tenantId") Long tenantId);

    List<VchTemplateRow> findPage(@Param("tenantId") Long tenantId,
                                  @Param("templateCode") String templateCode,
                                  @Param("templateName") String templateName,
                                  @Param("bizModelCode") String bizModelCode,
                                  @Param("eventTypeCode") String eventTypeCode,
                                  @Param("acctBookId") Long acctBookId,
                                  @Param("status") String status,
                                  @Param("offset") int offset,
                                  @Param("size") int size);

    long countPage(@Param("tenantId") Long tenantId,
                   @Param("templateCode") String templateCode,
                   @Param("templateName") String templateName,
                   @Param("bizModelCode") String bizModelCode,
                   @Param("eventTypeCode") String eventTypeCode,
                   @Param("acctBookId") Long acctBookId,
                   @Param("status") String status);

    VchTemplateRow findById(@Param("templateId") Long templateId);

    void insertTemplate(Map<String, Object> row);

    void updateDraft(Map<String, Object> row);

    void publish(@Param("templateId") Long templateId, @Param("publishBy") Long publishBy);

    void disable(@Param("templateId") Long templateId);

    Integer maxVersion(@Param("tenantId") Long tenantId, @Param("templateCode") String templateCode);

    Long findPublishedIdByCode(@Param("tenantId") Long tenantId, @Param("templateCode") String templateCode);

    void insertRules(@Param("tenantId") Long tenantId, @Param("templateId") Long templateId,
                     @Param("rules") List<Map<String, Object>> rules);

    void deleteRules(@Param("templateId") Long templateId);

    long countRulesByAccount(@Param("tenantId") Long tenantId,
                             @Param("bookId") Long bookId,
                             @Param("accountCode") String accountCode);
}

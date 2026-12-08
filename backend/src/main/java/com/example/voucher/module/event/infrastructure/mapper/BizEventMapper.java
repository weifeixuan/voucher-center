package com.example.voucher.module.event.infrastructure.mapper;

import com.example.voucher.module.event.infrastructure.entity.BizEventRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

@Mapper
public interface BizEventMapper {

    BizEventRow findByKey(@Param("tenantId") Long tenantId,
                          @Param("sourceSystem") String sourceSystem,
                          @Param("sourceEventNo") String sourceEventNo);

    void insert(Map<String, Object> row);

    void updateRequest(Map<String, Object> row);

    void updateResult(@Param("id") Long id, @Param("status") String status,
                      @Param("matchedTemplateId") Long matchedTemplateId,
                      @Param("errorMsg") String errorMsg);
}

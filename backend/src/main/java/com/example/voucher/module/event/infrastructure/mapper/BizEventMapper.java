package com.example.voucher.module.event.infrastructure.mapper;

import com.example.voucher.module.event.infrastructure.entity.BizEventRow;
import com.example.voucher.module.event.infrastructure.entity.EventDetailRow;
import com.example.voucher.module.event.infrastructure.entity.EventListRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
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

    List<EventListRow> findPage(@Param("sourceSystem") String sourceSystem,
                                @Param("status") String status,
                                @Param("bookCode") String bookCode,
                                @Param("sourceEventNo") String sourceEventNo,
                                @Param("bizModel") String bizModel,
                                @Param("eventType") String eventType,
                                @Param("dateFrom") LocalDate dateFrom,
                                @Param("dateTo") LocalDate dateTo,
                                @Param("offset") int offset,
                                @Param("size") int size);

    long countPage(@Param("sourceSystem") String sourceSystem,
                   @Param("status") String status,
                   @Param("bookCode") String bookCode,
                   @Param("sourceEventNo") String sourceEventNo,
                   @Param("bizModel") String bizModel,
                   @Param("eventType") String eventType,
                   @Param("dateFrom") LocalDate dateFrom,
                   @Param("dateTo") LocalDate dateTo);

    EventDetailRow findDetailById(@Param("id") Long id);
}

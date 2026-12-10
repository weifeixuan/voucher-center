package com.example.voucher.module.tenant.infrastructure.mapper;

import com.example.voucher.module.tenant.infrastructure.entity.AcctBookRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface BookMapper {

    AcctBookRow findBook(@Param("tenantId") Long tenantId, @Param("bookCode") String bookCode);

    AcctBookRow lockBook(@Param("id") Long id);

    java.util.List<AcctBookRow> findByTenant(@Param("tenantId") Long tenantId);

    List<AcctBookRow> findPage(@Param("tenantId") Long tenantId,
                               @Param("bookCode") String bookCode,
                               @Param("bookName") String bookName,
                               @Param("targetSystem") String targetSystem,
                               @Param("status") String status,
                               @Param("offset") int offset,
                               @Param("size") int size);

    long countPage(@Param("tenantId") Long tenantId,
                   @Param("bookCode") String bookCode,
                   @Param("bookName") String bookName,
                   @Param("targetSystem") String targetSystem,
                   @Param("status") String status);

    AcctBookRow findById(@Param("bookId") Long bookId);

    List<AcctBookRow> findOptions(@Param("tenantId") Long tenantId);

    void insert(Map<String, Object> row);

    void update(@Param("bookId") Long bookId, @Param("bookName") String bookName,
                @Param("targetSystem") String targetSystem, @Param("status") String status);
}

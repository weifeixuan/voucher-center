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

    AcctBookRow findById(@Param("bookId") Long bookId);

    void insert(Map<String, Object> row);

    void update(@Param("bookId") Long bookId, @Param("bookName") String bookName,
                @Param("targetSystem") String targetSystem, @Param("status") String status);
}

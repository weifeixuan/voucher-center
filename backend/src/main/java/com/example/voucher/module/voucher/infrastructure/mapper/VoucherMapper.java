package com.example.voucher.module.voucher.infrastructure.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface VoucherMapper {

    String findMaxVoucherNo(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                            @Param("prefix") String prefix);

    void insertVoucher(Map<String, Object> row);

    void insertEntries(@Param("entries") List<Map<String, Object>> entries);

    String findVoucherNoByEventId(@Param("tenantId") Long tenantId, @Param("eventId") Long eventId);
}

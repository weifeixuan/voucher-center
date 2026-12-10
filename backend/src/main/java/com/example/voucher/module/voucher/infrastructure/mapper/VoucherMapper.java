package com.example.voucher.module.voucher.infrastructure.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.voucher.module.voucher.infrastructure.entity.VoucherEntryRow;
import com.example.voucher.module.voucher.infrastructure.entity.VoucherDetailRow;
import com.example.voucher.module.voucher.infrastructure.entity.VoucherEventNoRow;
import com.example.voucher.module.voucher.infrastructure.entity.VoucherListRow;
import com.example.voucher.module.voucher.infrastructure.entity.VoucherPushRow;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;

@Mapper
public interface VoucherMapper {

    String findMaxVoucherNo(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                            @Param("prefix") String prefix);

    void insertVoucher(Map<String, Object> row);

    void insertEntries(@Param("entries") List<Map<String, Object>> entries);

    String findVoucherNoByEventId(@Param("tenantId") Long tenantId, @Param("eventId") Long eventId);

    VoucherPushRow findVoucherForPush(@Param("tenantId") Long tenantId,
                                      @Param("voucherId") Long voucherId);

    List<VoucherEntryRow> findEntriesForPush(@Param("tenantId") Long tenantId,
                                             @Param("voucherId") Long voucherId);

    List<VoucherEventNoRow> findVoucherNosByEventIds(@Param("tenantId") Long tenantId,
                                                     @Param("eventIds") List<Long> eventIds);

    List<VoucherListRow> findPage(@Param("bookCode") String bookCode,
                                  @Param("voucherNo") String voucherNo,
                                  @Param("status") String status,
                                  @Param("postingDateFrom") LocalDate postingDateFrom,
                                  @Param("postingDateTo") LocalDate postingDateTo,
                                  @Param("offset") int offset,
                                  @Param("size") int size);

    long countPage(@Param("bookCode") String bookCode,
                   @Param("voucherNo") String voucherNo,
                   @Param("status") String status,
                   @Param("postingDateFrom") LocalDate postingDateFrom,
                   @Param("postingDateTo") LocalDate postingDateTo);

    VoucherDetailRow findDetailById(@Param("id") Long id);

    List<VoucherEntryRow> findEntries(@Param("tenantId") Long tenantId,
                                      @Param("voucherId") Long voucherId);
}

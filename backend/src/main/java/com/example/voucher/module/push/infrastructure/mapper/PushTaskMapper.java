package com.example.voucher.module.push.infrastructure.mapper;

import com.example.voucher.module.push.infrastructure.entity.PushTaskRow;
import com.example.voucher.module.push.infrastructure.entity.PushTaskSummaryRow;
import com.example.voucher.module.push.infrastructure.entity.PushTaskViewRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface PushTaskMapper {

    void insert(java.util.Map<String, Object> row);

    List<PushTaskRow> findDue(@Param("limit") int limit);

    void markPushing(@Param("id") Long id);

    void markSuccess(@Param("id") Long id, @Param("requestPayload") String requestPayload,
                     @Param("responsePayload") String responsePayload,
                     @Param("extVoucherNo") String extVoucherNo,
                     @Param("extVoucherId") String extVoucherId);

    void markPendingRetry(@Param("id") Long id, @Param("requestPayload") String requestPayload,
                          @Param("responsePayload") String responsePayload,
                          @Param("nextRetryTime") LocalDateTime nextRetryTime,
                          @Param("errorCode") String errorCode, @Param("errorMsg") String errorMsg);

    void markFailed(@Param("id") Long id, @Param("requestPayload") String requestPayload,
                    @Param("responsePayload") String responsePayload,
                    @Param("errorCode") String errorCode, @Param("errorMsg") String errorMsg);

    int recoverTimedOut(@Param("timeoutSeconds") int timeoutSeconds);

    PushTaskRow findTask(@Param("tenantId") Long tenantId, @Param("id") Long id);

    List<PushTaskViewRow> findViews(@Param("status") String status,
                                    @Param("bookCode") String bookCode,
                                    @Param("voucherNo") String voucherNo,
                                    @Param("offset") int offset,
                                    @Param("size") int size);

    long countViews(@Param("status") String status, @Param("bookCode") String bookCode,
                    @Param("voucherNo") String voucherNo);

    List<PushTaskSummaryRow> findSummariesByVoucherIds(
            @Param("tenantId") Long tenantId, @Param("voucherIds") List<Long> voucherIds);

    void resetForRetry(@Param("tenantId") Long tenantId, @Param("id") Long id);
}

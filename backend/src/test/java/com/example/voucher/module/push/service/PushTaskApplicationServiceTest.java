package com.example.voucher.module.push.service;

import com.example.voucher.common.enums.TargetSystem;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.config.PushProperties;
import com.example.voucher.module.push.domain.PushGatewayPort;
import com.example.voucher.module.push.domain.PushResult;
import com.example.voucher.module.push.domain.PushRetryPolicy;
import com.example.voucher.module.push.domain.PushRetryPolicyPort;
import com.example.voucher.module.push.domain.PushTask;
import com.example.voucher.module.push.domain.PushTaskExecutionUseCase;
import com.example.voucher.module.push.domain.PushTaskStatus;
import com.example.voucher.module.push.domain.PushVoucherSource;
import com.example.voucher.module.push.domain.PushVoucherSourcePort;
import com.example.voucher.module.push.domain.VoucherPushRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PushTaskApplicationServiceTest {

    @Test
    void unsupportedPlatformFailsWithoutRetryAndPreservesErrorCode() {
        PushTaskClaimService claimService = mock(PushTaskClaimService.class);
        PushTaskResultService resultService = mock(PushTaskResultService.class);
        PushVoucherSourcePort sourcePort = mock(PushVoucherSourcePort.class);
        PushGatewayPort gatewayPort = mock(PushGatewayPort.class);
        PushRetryPolicyPort retryPolicyPort = mock(PushRetryPolicyPort.class);
        PushTask task = new PushTask(1L, 1L, 10L, "REQ-1", PushTaskStatus.PUSHING, 1,
                null, null, null, null, null, LocalDateTime.now(), null);
        VoucherPushRequest request = new VoucherPushRequest("MOCK001", "REQ-1", "记-001",
                "记", LocalDate.of(2026, 12, 9), "测试", BigDecimal.ONE, BigDecimal.ONE,
                List.of());
        PushTaskApplicationService service = new PushTaskApplicationService(
                claimService, resultService, sourcePort, gatewayPort, retryPolicyPort,
                new PushTaskExecutionUseCase(), new PushProperties(true, 20, 300),
                new ObjectMapper());
        when(claimService.claimDue(20)).thenReturn(List.of(task));
        when(sourcePort.load(1L, 10L, "REQ-1")).thenReturn(Optional.of(
                new PushVoucherSource(TargetSystem.MOCK, "MOCK001", request)));
        when(retryPolicyPort.forBook("MOCK001")).thenReturn(new PushRetryPolicy(5, List.of(60)));
        when(gatewayPort.push(eq(TargetSystem.MOCK), any())).thenThrow(
                new BizException(ErrorCode.PLATFORM_NOT_SUPPORTED, "没有下游适配器"));

        service.dispatchDueTasks();

        ArgumentCaptor<PushResult> resultCaptor = ArgumentCaptor.forClass(PushResult.class);
        verify(resultService).recordFailed(eq(task), resultCaptor.capture(), anyString(), anyString());
        verify(resultService, never()).recordPendingRetry(any(), any(), any(), anyString(), anyString());
        assertThat(resultCaptor.getValue().errorCode()).isEqualTo("PLATFORM_NOT_SUPPORTED");
        assertThat(resultCaptor.getValue().retryable()).isFalse();
    }
}

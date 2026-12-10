package com.example.voucher.module.tenant.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.tenant.infrastructure.entity.AcctBookRow;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookApplicationServiceTest {

    private BookMapper bookMapper;
    private BookApplicationService service;

    @BeforeEach
    void setUp() {
        TenantContext.set(1L, 9L);
        bookMapper = mock(BookMapper.class);
        service = new BookApplicationService(bookMapper);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void metadataExposesTargetSystemDescriptions() {
        when(bookMapper.findOptions(1L)).thenReturn(List.of());
        assertThat(service.metadata().targetSystems())
                .contains(new com.example.voucher.module.tenant.service.dto.BookMetadataResponse.Option(
                        "MOCK", "模拟下游"));
    }

    @Test
    void updateWithoutStatusKeepsCurrentStatus() {
        AcctBookRow book = new AcctBookRow();
        book.setId(10L);
        book.setStatus("DISABLED");
        when(bookMapper.findById(10L)).thenReturn(book);

        service.update(10L, "新名称", "MOCK", null);

        verify(bookMapper).update(10L, "新名称", "MOCK", "DISABLED");
    }

    @Test
    void unknownTargetSystemIsRejected() {
        AcctBookRow book = new AcctBookRow();
        book.setId(10L);
        book.setStatus("ENABLED");
        when(bookMapper.findById(10L)).thenReturn(book);

        assertThatThrownBy(() -> service.update(10L, "新名称", "UNKNOWN", "ENABLED"))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }
}

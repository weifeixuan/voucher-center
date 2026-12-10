package com.example.voucher.module.account.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.account.domain.AccountReferenceCheckPort;
import com.example.voucher.module.account.domain.BookLookupPort;
import com.example.voucher.module.account.infrastructure.entity.AcctAccountRow;
import com.example.voucher.module.account.infrastructure.entity.AcctAccountRouteRow;
import com.example.voucher.module.account.infrastructure.mapper.AccountMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountApplicationServiceTest {

    private AccountMapper accountMapper;
    private AccountReferenceCheckPort referenceCheckPort;
    private AccountApplicationService service;

    @BeforeEach
    void setUp() {
        TenantContext.set(1L, 9L);
        accountMapper = mock(AccountMapper.class);
        BookLookupPort bookLookupPort = mock(BookLookupPort.class);
        referenceCheckPort = mock(AccountReferenceCheckPort.class);
        when(bookLookupPort.exists(10L)).thenReturn(true);
        service = new AccountApplicationService(accountMapper, bookLookupPort, referenceCheckPort);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void listUsesPageOffsetAndMapsRows() {
        AcctAccountRow row = account(7L, "1001", "银行存款");
        when(accountMapper.findAccountsPage(1L, 10L, null, null, 20, 20))
                .thenReturn(List.of(row));
        when(accountMapper.countAccounts(1L, 10L, null, null)).thenReturn(41L);

        var result = service.listAccounts(10L, null, null, 2, 20);

        assertThat(result.page()).isEqualTo(2);
        assertThat(result.total()).isEqualTo(41L);
        assertThat(result.items()).singleElement()
                .satisfies(item -> assertThat(item.accountCode()).isEqualTo("1001"));
    }

    @Test
    void deleteRejectsAccountReferencedByRoute() {
        AcctAccountRow account = account(7L, "1001", "银行存款");
        when(accountMapper.findAccountById(1L, 10L, 7L)).thenReturn(account);
        when(accountMapper.countRouteReferences(1L, 10L, "1001")).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteAccount(10L, 7L))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        verify(accountMapper, never()).deleteAccount(anyLong(), anyLong(), anyLong());
    }

    @Test
    void routeDimensionMustBeUnique() {
        when(accountMapper.findAccount(1L, 10L, "1001")).thenReturn(account(7L, "1001", "银行存款"));
        AcctAccountRouteRow existing = new AcctAccountRouteRow();
        existing.setId(3L);
        when(accountMapper.findRoute(1L, 10L, "PRODUCT", "P01")).thenReturn(existing);

        assertThatThrownBy(() -> service.createRoute(10L, "PRODUCT", "P01", "1001"))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.ROUTE_EXISTS));
        verify(accountMapper, never()).insertRoute(any());
    }

    private AcctAccountRow account(Long id, String code, String name) {
        AcctAccountRow row = new AcctAccountRow();
        row.setId(id);
        row.setAccountCode(code);
        row.setAccountName(name);
        return row;
    }
}

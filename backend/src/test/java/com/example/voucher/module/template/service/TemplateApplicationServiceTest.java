package com.example.voucher.module.template.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.template.domain.TemplateAccountLookupPort;
import com.example.voucher.module.template.infrastructure.mapper.TemplateMapper;
import com.example.voucher.module.template.service.dto.TemplateDraftCommand;
import com.example.voucher.module.template.service.dto.TemplateRuleCommand;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TemplateApplicationServiceTest {

    private TemplateAccountLookupPort accountLookupPort;
    private TemplateApplicationService service;

    @BeforeEach
    void setUp() {
        TenantContext.set(1L, 9L);
        accountLookupPort = mock(TemplateAccountLookupPort.class);
        service = new TemplateApplicationService(mock(TemplateMapper.class),
                accountLookupPort, new ObjectMapper());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void duplicateRuleCodesAreRejected() {
        assertThatThrownBy(() -> service.createDraft(command(List.of(
                rule("R1", 1, "DEBIT"), rule("R1", 2, "CREDIT")))))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }

    @Test
    void fixedAccountMustBelongToSelectedBook() {
        when(accountLookupPort.exists(1L, 10L, "1001")).thenReturn(false);

        assertThatThrownBy(() -> service.createDraft(command(List.of(rule("R1", 1, "DEBIT")))))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }

    private TemplateDraftCommand command(List<TemplateRuleCommand> rules) {
        return new TemplateDraftCommand("TPL", "模板", "LOAN", "COMMENCED", 10L, "记",
                "[]", 0, "摘要", rules);
    }

    private TemplateRuleCommand rule(String code, int lineNo, String side) {
        return new TemplateRuleCommand(code, lineNo, side, "FIXED", "1001", null,
                "ITEM", "PRINCIPAL", null, null, null, null, true);
    }
}

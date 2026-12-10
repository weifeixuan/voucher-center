package com.example.voucher.common.enums;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TargetSystemTest {

    @Test
    void knownCodeResolvesToChineseDescription() {
        assertThat(TargetSystem.fromCode("MOCK").desc()).isEqualTo("模拟下游");
    }

    @Test
    void unknownCodeIsRejected() {
        assertThatThrownBy(() -> TargetSystem.fromCode("UNKNOWN"))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }
}

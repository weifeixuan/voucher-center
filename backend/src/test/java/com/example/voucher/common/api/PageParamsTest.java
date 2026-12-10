package com.example.voucher.common.api;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageParamsTest {

    @Test
    void defaultsAndOffsetFollowContract() {
        PageParams defaults = PageParams.of(null, null);
        assertThat(defaults.page()).isEqualTo(1);
        assertThat(defaults.size()).isEqualTo(20);
        assertThat(defaults.offset()).isZero();

        PageParams secondPage = PageParams.of(2, 100);
        assertThat(secondPage.offset()).isEqualTo(100);
    }

    @Test
    void invalidPageAndSizeAreRejected() {
        assertThatThrownBy(() -> PageParams.of(0, 20))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
        assertThatThrownBy(() -> PageParams.of(1, 101))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.errorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }
}

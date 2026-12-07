package com.example.voucher.config;

import com.example.voucher.common.enums.TargetSystem;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 下游连接配置检查的单元测试。
 */
class DownstreamConfigValidatorTest {

    @Test
    void 模拟下游在开发环境可以使用() {
        DownstreamProperties properties = new DownstreamProperties(List.of(mockBook("MOCK001")));

        assertThatCode(() -> validator(properties, "dev").validate()).doesNotThrowAnyException();
    }

    @Test
    void 生产环境不允许使用模拟下游() {
        DownstreamProperties properties = new DownstreamProperties(List.of(mockBook("MOCK001")));

        assertThatThrownBy(() -> validator(properties, "prod").validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("生产环境不允许有账套使用模拟下游");
    }

    @Test
    void 真实下游缺少接口地址时启动失败() {
        DownstreamProperties.Book book = new DownstreamProperties.Book("NC001", TargetSystem.YONYOU_NC,
                " ", 5000L, 30000L, new DownstreamProperties.Book.Auth("voucher_api", "secret"));

        assertThatThrownBy(() -> validator(new DownstreamProperties(List.of(book)), "dev").validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("接口地址");
    }

    @Test
    void 真实下游配置完整时通过检查() {
        DownstreamProperties.Book book = new DownstreamProperties.Book("NC001", TargetSystem.YONYOU_NC,
                "http://nc.example.com", 5000L, 30000L,
                new DownstreamProperties.Book.Auth("voucher_api", "secret"));

        assertThatCode(() -> validator(new DownstreamProperties(List.of(book)), "prod").validate())
                .doesNotThrowAnyException();
    }

    @Test
    void 账套编码重复时启动失败() {
        DownstreamProperties properties = new DownstreamProperties(
                List.of(mockBook("NC001"), mockBook("NC001")));

        assertThatThrownBy(() -> validator(properties, "dev").validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("账套编码重复");
    }

    private DownstreamProperties.Book mockBook(String bookCode) {
        return new DownstreamProperties.Book(bookCode, TargetSystem.MOCK, null, null, null, null);
    }

    private DownstreamConfigValidator validator(DownstreamProperties properties, String profile) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profile);
        return new DownstreamConfigValidator(properties, environment);
    }
}

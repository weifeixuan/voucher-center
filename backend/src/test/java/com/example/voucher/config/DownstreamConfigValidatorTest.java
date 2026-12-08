package com.example.voucher.config;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 下游连接配置检查的单元测试。数据库里的账套用模拟的 JdbcTemplate 返回，不连接真实数据库。
 */
class DownstreamConfigValidatorTest {

    @Test
    void mockDownstreamAllowedInDev() {
        DownstreamConfigValidator validator = validator(new DownstreamProperties(List.of(), null), "dev",
                List.of(Map.<String, Object>of("book_code", "MOCK001", "target_system", "MOCK")));

        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    void mockDownstreamRejectedInProd() {
        DownstreamConfigValidator validator = validator(new DownstreamProperties(List.of(), null), "prod",
                List.of(Map.<String, Object>of("book_code", "MOCK001", "target_system", "MOCK")));

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("生产环境不允许有账套使用模拟下游");
    }

    @Test
    void realDownstreamMissingBaseUrlFails() {
        DownstreamProperties.Book book = new DownstreamProperties.Book("NC001", " ", 5000L, 30000L,
                new DownstreamProperties.Book.Auth("voucher_api", "secret"), null);
        DownstreamConfigValidator validator = validator(new DownstreamProperties(List.of(book), null), "dev",
                List.of(Map.<String, Object>of("book_code", "NC001", "target_system", "YONYOU_NC")));

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("接口地址");
    }

    @Test
    void completeRealDownstreamPasses() {
        DownstreamProperties.Book book = new DownstreamProperties.Book("NC001", "http://nc.example.com",
                5000L, 30000L, new DownstreamProperties.Book.Auth("voucher_api", "secret"), null);
        DownstreamConfigValidator validator = validator(new DownstreamProperties(List.of(book), null), "prod",
                List.of(Map.<String, Object>of("book_code", "NC001", "target_system", "YONYOU_NC")));

        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    void duplicateBookCodeFails() {
        DownstreamProperties.Book book = new DownstreamProperties.Book("NC001", "http://nc.example.com",
                5000L, 30000L, new DownstreamProperties.Book.Auth("voucher_api", "secret"), null);
        DownstreamConfigValidator validator = validator(
                new DownstreamProperties(List.of(book, book), null), "dev", List.of());

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("账套编码重复");
    }

    @Test
    void enabledRealBookWithoutConfigFails() {
        DownstreamConfigValidator validator = validator(new DownstreamProperties(List.of(), null), "dev",
                List.of(Map.<String, Object>of("book_code", "NC001", "target_system", "YONYOU_NC")));

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("缺少下游连接配置");
    }

    @Test
    void invalidRetryPolicyFails() {
        DownstreamProperties.Book.RetryPolicy policy =
                new DownstreamProperties.Book.RetryPolicy(0, List.of(60));
        DownstreamProperties.Book book = new DownstreamProperties.Book("NC001", "http://nc.example.com",
                5000L, 30000L, new DownstreamProperties.Book.Auth("voucher_api", "secret"), policy);
        DownstreamConfigValidator validator = validator(new DownstreamProperties(List.of(book), null), "dev",
                List.of(Map.<String, Object>of("book_code", "NC001", "target_system", "YONYOU_NC")));

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("max-retry");
    }

    private DownstreamConfigValidator validator(DownstreamProperties properties, String profile,
                                                List<Map<String, Object>> databaseBooks) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profile);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForList(anyString())).thenReturn(databaseBooks);
        return new DownstreamConfigValidator(properties, environment, jdbcTemplate);
    }
}

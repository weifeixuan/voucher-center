package com.example.voucher.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 应用启动时检查下游连接配置，有问题就直接让应用启动失败，避免运行到推送时才发现。
 *
 * <p>检查四项：
 * <ol>
 *   <li>配置里的账套编码不能重复，真实下游必须配置接口地址、超时时间和登录账号。</li>
 *   <li>重试策略如果配置了，次数和间隔必须合法。</li>
 *   <li>生产环境不允许有账套使用模拟下游，否则凭证会被误认为已推送。</li>
 *   <li>数据库里每个启用的真实下游账套都必须有对应的连接配置。</li>
 * </ol>
 *
 * <p>平台类型以数据库 {@code acct_book.target_system} 为准，配置文件不再重复。
 */
@Component
public class DownstreamConfigValidator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DownstreamConfigValidator.class);
    private static final String PRODUCTION_PROFILE = "prod";
    private static final String MOCK = "MOCK";

    private final DownstreamProperties properties;
    private final Environment environment;
    private final JdbcTemplate jdbcTemplate;

    public DownstreamConfigValidator(DownstreamProperties properties, Environment environment,
                                     JdbcTemplate jdbcTemplate) {
        this.properties = properties;
        this.environment = environment;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        validate();
    }

    /** 执行检查，有问题时抛出异常，应用因此启动失败 */
    void validate() {
        boolean production = List.of(environment.getActiveProfiles()).contains(PRODUCTION_PROFILE);
        Set<String> configuredBookCodes = validateConfiguredBooks();
        validateRetryPolicy(properties.defaultRetryPolicy(), "默认");
        validateBooksInDatabase(configuredBookCodes, production);
        log.info("下游连接配置检查通过：配置文件 {} 个账套", properties.books().size());
    }

    private Set<String> validateConfiguredBooks() {
        Set<String> bookCodes = new HashSet<>();
        for (DownstreamProperties.Book book : properties.books()) {
            if (book.bookCode() == null || book.bookCode().isBlank()) {
                throw new IllegalStateException("下游连接配置缺少账套编码（book-code）");
            }
            if (!bookCodes.add(book.bookCode())) {
                throw new IllegalStateException("下游连接配置里账套编码重复：" + book.bookCode());
            }
            requireText(book.baseUrl(), book.bookCode(), "接口地址（base-url）");
            requirePositive(book.connectTimeoutMs(), book.bookCode(), "连接超时时间（connect-timeout-ms）");
            requirePositive(book.readTimeoutMs(), book.bookCode(), "读取超时时间（read-timeout-ms）");
            if (book.auth() == null) {
                throw new IllegalStateException("账套 " + book.bookCode() + " 的下游连接配置缺少登录账号（auth）");
            }
            requireText(book.auth().user(), book.bookCode(), "登录账号（auth.user）");
            requireText(book.auth().password(), book.bookCode(), "密码（auth.password）");
            validateRetryPolicy(book.retryPolicy(), book.bookCode());
        }
        return bookCodes;
    }

    private void validateBooksInDatabase(Set<String> configuredBookCodes, boolean production) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT book_code, target_system FROM acct_book WHERE status = 'ENABLED'");
        for (Map<String, Object> row : rows) {
            String bookCode = String.valueOf(row.get("book_code"));
            String targetSystem = String.valueOf(row.get("target_system"));
            if (MOCK.equals(targetSystem)) {
                if (production) {
                    throw new IllegalStateException("生产环境不允许有账套使用模拟下游（MOCK）：" + bookCode);
                }
                continue;
            }
            if (!configuredBookCodes.contains(bookCode)) {
                throw new IllegalStateException("启用的账套 " + bookCode + " 缺少下游连接配置（voucher.platform.books）");
            }
        }
    }

    private void validateRetryPolicy(DownstreamProperties.Book.RetryPolicy policy, String bookCode) {
        if (policy == null) {
            return;
        }
        if (policy.maxRetry() == null || policy.maxRetry() <= 0) {
            throw new IllegalStateException("账套 " + bookCode + " 的重试策略里 max-retry 必须大于 0");
        }
        if (policy.intervals() == null || policy.intervals().isEmpty()) {
            throw new IllegalStateException("账套 " + bookCode + " 的重试策略里 intervals 不能为空");
        }
        if (policy.intervals().stream().anyMatch(interval -> interval == null || interval <= 0)) {
            throw new IllegalStateException("账套 " + bookCode + " 的重试策略里 intervals 必须都是大于 0 的秒数");
        }
    }

    private void requireText(String value, String bookCode, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("账套 " + bookCode + " 的下游连接配置缺少" + name);
        }
    }

    private void requirePositive(Long value, String bookCode, String name) {
        if (value == null || value <= 0) {
            throw new IllegalStateException("账套 " + bookCode + " 的下游连接配置里" + name + "必须大于 0");
        }
    }
}

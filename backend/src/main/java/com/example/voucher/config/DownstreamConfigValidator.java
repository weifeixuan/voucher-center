package com.example.voucher.config;

import com.example.voucher.common.enums.TargetSystem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 应用启动时检查下游连接配置，有问题就直接让应用启动失败，避免运行到推送时才发现。
 *
 * <p>检查三项：
 * <ol>
 *   <li>账套编码不能重复。</li>
 *   <li>生产环境不允许有账套使用模拟下游，否则凭证会被误认为已推送。</li>
 *   <li>真实下游的账套必须配置接口地址、超时时间和登录账号。</li>
 * </ol>
 *
 * <p>“数据库里每个启用的账套都有对应的连接配置”这一项依赖账套模块，账套模块实现时再补充到这里。
 */
@Component
public class DownstreamConfigValidator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DownstreamConfigValidator.class);
    private static final String PRODUCTION_PROFILE = "prod";

    private final DownstreamProperties properties;
    private final Environment environment;

    public DownstreamConfigValidator(DownstreamProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        validate();
    }

    /** 执行检查，有问题时抛出异常，应用因此启动失败 */
    void validate() {
        boolean production = List.of(environment.getActiveProfiles()).contains(PRODUCTION_PROFILE);
        Set<String> bookCodes = new HashSet<>();
        for (DownstreamProperties.Book book : properties.books()) {
            if (book.bookCode() == null || book.bookCode().isBlank()) {
                throw new IllegalStateException("下游连接配置缺少账套编码（book-code）");
            }
            if (!bookCodes.add(book.bookCode())) {
                throw new IllegalStateException("下游连接配置里账套编码重复：" + book.bookCode());
            }
            if (book.platform() == null) {
                throw new IllegalStateException("账套 " + book.bookCode() + " 的下游连接配置缺少平台类型（platform）");
            }
            if (book.platform() == TargetSystem.MOCK) {
                if (production) {
                    throw new IllegalStateException("生产环境不允许有账套使用模拟下游（MOCK）：" + book.bookCode());
                }
                continue;
            }
            requireText(book.baseUrl(), book.bookCode(), "接口地址（base-url）");
            requirePositive(book.connectTimeoutMs(), book.bookCode(), "连接超时时间（connect-timeout-ms）");
            requirePositive(book.readTimeoutMs(), book.bookCode(), "读取超时时间（read-timeout-ms）");
            if (book.auth() == null) {
                throw new IllegalStateException("账套 " + book.bookCode() + " 的下游连接配置缺少登录账号（auth）");
            }
            requireText(book.auth().user(), book.bookCode(), "登录账号（auth.user）");
            requireText(book.auth().password(), book.bookCode(), "密码（auth.password）");
        }
        log.info("下游连接配置检查通过，共 {} 个账套", properties.books().size());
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

package com.example.voucher.config;

import org.mybatis.spring.boot.autoconfigure.ConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis 配置。目前只做一件事：注册租户拦截器。
 */
@Configuration(proxyBeanMethods = false)
public class MybatisConfig {

    @Bean
    public ConfigurationCustomizer tenantInterceptorCustomizer() {
        return configuration -> configuration.addInterceptor(new TenantInterceptor());
    }
}

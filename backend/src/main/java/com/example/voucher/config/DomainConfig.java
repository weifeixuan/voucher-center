package com.example.voucher.config;

import com.example.voucher.module.template.domain.DefaultTemplateMatcher;
import com.example.voucher.module.template.domain.TemplateMatcher;
import com.example.voucher.module.voucher.domain.BalanceChecker;
import com.example.voucher.module.voucher.domain.DefaultBalanceChecker;
import com.example.voucher.module.voucher.domain.DefaultEntryCalculator;
import com.example.voucher.module.voucher.domain.EntryCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class DomainConfig {

    @Bean
    public TemplateMatcher templateMatcher() {
        return new DefaultTemplateMatcher();
    }

    @Bean
    public EntryCalculator entryCalculator() {
        return new DefaultEntryCalculator();
    }

    @Bean
    public BalanceChecker balanceChecker() {
        return new DefaultBalanceChecker();
    }
}

package com.example.voucher.module.push.infrastructure;

import com.example.voucher.module.push.domain.PushTaskExecutionUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 推送领域对象装配。 */
@Configuration
public class PushDomainConfiguration {

    @Bean
    public PushTaskExecutionUseCase pushTaskExecutionUseCase() {
        return new PushTaskExecutionUseCase();
    }
}

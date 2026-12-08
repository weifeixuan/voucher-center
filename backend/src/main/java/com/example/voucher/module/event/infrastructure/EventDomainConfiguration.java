package com.example.voucher.module.event.infrastructure;

import com.example.voucher.module.event.domain.EventGenerationUseCase;
import com.example.voucher.module.event.domain.EventQueryUseCase;
import com.example.voucher.module.event.domain.EventRepository;
import com.example.voucher.module.event.domain.PushTaskRegistrarPort;
import com.example.voucher.module.event.domain.TemplateRoutePort;
import com.example.voucher.module.event.domain.TenantBookGatePort;
import com.example.voucher.module.event.domain.VoucherGenerationPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 装配事件用例和各模块适配器。 */
@Configuration(proxyBeanMethods = false)
public class EventDomainConfiguration {

    @Bean
    public EventGenerationUseCase eventGenerationUseCase(TenantBookGatePort tenantBookGate,
                                                         EventRepository eventRepository,
                                                         TemplateRoutePort templateRoutePort,
                                                         VoucherGenerationPort voucherGenerationPort,
                                                         PushTaskRegistrarPort pushTaskRegistrarPort) {
        return new EventGenerationUseCase(tenantBookGate, eventRepository, templateRoutePort,
                voucherGenerationPort, pushTaskRegistrarPort);
    }

    @Bean
    public EventQueryUseCase eventQueryUseCase(TenantBookGatePort tenantBookGate,
                                               EventRepository eventRepository) {
        return new EventQueryUseCase(tenantBookGate, eventRepository);
    }
}

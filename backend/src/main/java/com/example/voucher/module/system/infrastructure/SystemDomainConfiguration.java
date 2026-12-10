package com.example.voucher.module.system.infrastructure;

import com.example.voucher.module.system.domain.LoginUseCase;
import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.domain.TenantStatusPort;
import com.example.voucher.module.system.domain.UserRepository;
import com.example.voucher.module.auth.domain.JwtTokenIssuer;
import com.example.voucher.module.auth.domain.PasswordHasher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** system 模块领域装配。 */
@Configuration(proxyBeanMethods = false)
public class SystemDomainConfiguration {

    @Bean
    public LoginUseCase loginUseCase(UserRepository userRepository,
                                     PasswordHasher passwordHasher,
                                     JwtTokenIssuer tokenIssuer,
                                     TenantStatusPort tenantStatusPort) {
        return new LoginUseCase(userRepository, passwordHasher, tokenIssuer, tenantStatusPort);
    }
}

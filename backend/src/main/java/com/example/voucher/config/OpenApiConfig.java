package com.example.voucher.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档配置。启动后访问 /swagger-ui.html 查看。
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("业务凭证中台接口")
                .description("上游推送接口的说明见《业务凭证中台_上游推送接口契约》")
                .version("v1"));
    }
}

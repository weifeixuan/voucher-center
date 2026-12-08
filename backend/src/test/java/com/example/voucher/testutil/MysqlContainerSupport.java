package com.example.voucher.testutil;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = "voucher.push.enabled=false")
@ActiveProfiles("dev")
@Testcontainers(disabledWithoutDocker = true)
public abstract class MysqlContainerSupport {

    private static MySQLContainer mysql;

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        MySQLContainer container = mysql();
        registry.add("spring.datasource.url", container::getJdbcUrl);
        registry.add("spring.datasource.username", container::getUsername);
        registry.add("spring.datasource.password", container::getPassword);
        registry.add("voucher.security.jwt-secret",
                () -> "test-secret-test-secret-test-secret-1234");
    }

    private static synchronized MySQLContainer mysql() {
        if (mysql == null) {
            mysql = new MySQLContainer("mysql:8.0")
                    .withDatabaseName("voucher_center")
                    .withUsername("voucher")
                    .withPassword("voucher");
            mysql.start();
        }
        return mysql;
    }
}

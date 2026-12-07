package com.example.voucher.integration;

import com.example.voucher.module.tenant.infrastructure.entity.TenantEntity;
import com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("docker")
@SpringBootTest
@Testcontainers
@ActiveProfiles("dev")
class FoundationIntegrationTest {

    @Container
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.0")
            .withDatabaseName("voucher_center")
            .withUsername("voucher")
            .withPassword("voucher");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("voucher.security.jwt-secret", () -> "test-secret-test-secret-test-secret-1234");
    }

    @Autowired
    private TenantMapper tenantMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void devSeedReadableByMyBatis() {
        TenantEntity tenant = tenantMapper.findByCode("T001");

        assertThat(tenant).isNotNull();
        assertThat(tenant.getTenantName()).isEqualTo("测试租户");
    }

    @Test
    void flywayCreatesAllBusinessTables() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = DATABASE() AND table_name <> 'flyway_schema_history'",
                Integer.class);

        assertThat(count).isEqualTo(14);
    }
}

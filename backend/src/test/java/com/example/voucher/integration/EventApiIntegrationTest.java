package com.example.voucher.integration;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("dev")
class EventApiIntegrationTest {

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
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void pushLoanDisbursementGeneratesVoucher() throws Exception {
        postEvent(body("T001", "E-001", "DISBURSED", "MOCK001",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100000.00}]", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.voucherNo").isNotEmpty());

        assertThat(count("SELECT COUNT(*) FROM biz_event WHERE source_event_no = 'E-001'")).isEqualTo(1);
        assertThat(countForEvent("vch", "E-001")).isEqualTo(1);
        assertThat(countEntries("E-001")).isEqualTo(2);
        assertThat(countTasks("E-001")).isEqualTo(1);
    }

    @Test
    void duplicatePushReturnsExistingVoucher() throws Exception {
        String body = body("T001", "E-002", "DISBURSED", "MOCK001",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100000.00}]", "");

        postEvent(body).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"));
        postEvent(body).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.voucherNo").isNotEmpty());

        assertThat(count("SELECT COUNT(*) FROM biz_event WHERE source_event_no = 'E-002'")).isEqualTo(1);
        assertThat(countForEvent("vch", "E-002")).isEqualTo(1);
        assertThat(countEntries("E-002")).isEqualTo(2);
        assertThat(countTasks("E-002")).isEqualTo(1);
    }

    @Test
    void unmatchedEventIsPersistedWithoutVoucher() throws Exception {
        postEvent(body("T001", "E-003", "UNKNOWN", "MOCK001",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100.00}]", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NOT_MATCHED"))
                .andExpect(jsonPath("$.data.voucherNo").value(""));

        assertThat(eventStatus("E-003")).isEqualTo("NOT_MATCHED");
        assertThat(countForEvent("vch", "E-003")).isZero();
    }

    @Test
    void missingAmountItemFailsWithoutVoucher() throws Exception {
        postEvent(body("T001", "E-004", "DISBURSED", "MOCK001",
                "[{\"item\":\"FEE\",\"amount\":1.00}]", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"))
                .andExpect(jsonPath("$.data.errorMsg",
                        org.hamcrest.Matchers.containsString("缺少模板需要的金额项")));

        assertThat(eventStatus("E-004")).isEqualTo("FAILED");
        assertThat(countForEvent("vch", "E-004")).isZero();
    }

    @Test
    void unbalancedTemplateFailsWithoutVoucher() throws Exception {
        postEvent(body("T001", "E-005", "UNBALANCED", "MOCK001",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100.00}]", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"))
                .andExpect(jsonPath("$.data.errorMsg").value(org.hamcrest.Matchers.containsString("借贷不平衡")));

        assertThat(eventStatus("E-005")).isEqualTo("FAILED");
        assertThat(countForEvent("vch", "E-005")).isZero();
    }

    @Test
    void queryUnknownEventReturns404() throws Exception {
        mockMvc.perform(get("/api/v1/events/NOPE")
                        .param("sourceSystem", "loan-core")
                        .param("tenantCode", "T001"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
    }

    @Test
    void missingBookReturns400() throws Exception {
        postEvent(body("T001", "E-006", "DISBURSED", "NOPE",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100.00}]", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BOOK_NOT_FOUND"));
    }

    @Test
    void refEventNoRejected() throws Exception {
        postEvent(body("T001", "E-007", "DISBURSED", "MOCK001",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100.00}]", ",\"refEventNo\":\"X\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void unknownTenantReturns400() throws Exception {
        postEvent(body("T999", "E-008", "DISBURSED", "MOCK001",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100.00}]", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
    }

    @Test
    void missingQueryParameterReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/events/E-001")
                        .param("tenantCode", "T001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void tenantIsolationHidesOtherTenantEvent() throws Exception {
        jdbcTemplate.update("INSERT IGNORE INTO tenant (id, tenant_code, tenant_name, status) "
                + "VALUES (2, 'T002', '隔离租户', 'ENABLED')");
        jdbcTemplate.update("INSERT IGNORE INTO acct_book "
                + "(id, tenant_id, book_code, book_name, target_system, status) "
                + "VALUES (2, 2, 'MOCK002', '隔离账套', 'MOCK', 'ENABLED')");

        postEvent(body("T002", "E-ISO", "UNKNOWN", "MOCK002",
                "[{\"item\":\"PRINCIPAL\",\"amount\":1.00}]", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NOT_MATCHED"));

        mockMvc.perform(get("/api/v1/events/E-ISO")
                        .param("sourceSystem", "loan-core")
                        .param("tenantCode", "T002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NOT_MATCHED"));

        mockMvc.perform(get("/api/v1/events/E-ISO")
                        .param("sourceSystem", "loan-core")
                        .param("tenantCode", "T001"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
    }

    @Test
    void voucherNumberCrossesFiveDigitsWithoutLexicalCollision() throws Exception {
        jdbcTemplate.update("INSERT IGNORE INTO vch (tenant_id, acct_book_id, event_id, template_id, "
                + "source_type, voucher_no, voucher_word, posting_date, total_debit, total_credit, "
                + "entry_count, status) VALUES (1, 1, 999999, 1, 'AUTO', '记-202612-9999', '记', "
                + "'2026-12-07', 1.00, 1.00, 1, 'GENERATED')");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vch WHERE voucher_no = ?", Integer.class, "记-202612-9999"))
                .isEqualTo(1);

        postEvent(body("T001", "E-9999", "DISBURSED", "MOCK001",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100.00}]", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.voucherNo").value("记-202612-10000"));
    }

    private org.springframework.test.web.servlet.ResultActions postEvent(String body) throws Exception {
        return mockMvc.perform(post("/api/v1/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String body(String tenantCode, String eventNo, String eventType, String bookCode,
                        String amounts, String extra) {
        return """
                {
                  "tenantCode": "%s",
                  "sourceSystem": "loan-core",
                  "sourceEventNo": "%s",
                  "bizModel": "LOAN",
                  "eventType": "%s",
                  "bookCode": "%s",
                  "bizDate": "2026-12-07",
                  "amounts": %s,
                  "dimensions": [{"code": "PRODUCT", "valueCode": "P01", "valueName": "个人消费贷"}]
                  %s
                }
                """.formatted(tenantCode, eventNo, eventType, bookCode, amounts, extra);
    }

    private String eventStatus(String eventNo) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM biz_event WHERE source_event_no = ?", String.class, eventNo);
    }

    private Integer countForEvent(String table, String eventNo) {
        return count("SELECT COUNT(*) FROM " + table
                + " WHERE event_id = (SELECT id FROM biz_event WHERE source_event_no = '" + eventNo + "')");
    }

    private Integer countEntries(String eventNo) {
        return count("SELECT COUNT(*) FROM vch_entry WHERE voucher_id IN "
                + "(SELECT id FROM vch WHERE event_id = (SELECT id FROM biz_event WHERE source_event_no = '"
                + eventNo + "'))");
    }

    private Integer countTasks(String eventNo) {
        return count("SELECT COUNT(*) FROM push_task WHERE voucher_id IN "
                + "(SELECT id FROM vch WHERE event_id = (SELECT id FROM biz_event WHERE source_event_no = '"
                + eventNo + "'))");
    }

    private Integer count(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }
}

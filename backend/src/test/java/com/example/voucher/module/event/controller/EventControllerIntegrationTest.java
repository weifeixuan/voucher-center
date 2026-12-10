package com.example.voucher.module.event.controller;

import com.example.voucher.testutil.MysqlContainerSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class EventControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void pushLoanDisbursementGeneratesVoucher() throws Exception {
        postEvent("EventControllerIntegrationTest-E001", "DISBURSED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.voucherNo").isNotEmpty());

        assertThat(eventCount("EventControllerIntegrationTest-E001")).isEqualTo(1);
        assertThat(countForEvent("vch", "EventControllerIntegrationTest-E001")).isEqualTo(1);
        assertThat(countEntries("EventControllerIntegrationTest-E001")).isEqualTo(2);
        assertThat(countTasks("EventControllerIntegrationTest-E001")).isEqualTo(1);
    }

    @Test
    void pushLoanRepaymentGeneratesBalancedVoucher() throws Exception {
        postAmounts("EventControllerIntegrationTest-EREPAY", "REPAY",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100.00}," +
                        "{\"item\":\"INTEREST\",\"amount\":5.00}]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.voucherNo").isNotEmpty());

        assertThat(countForEvent("vch", "EventControllerIntegrationTest-EREPAY")).isEqualTo(1);
        assertThat(countEntries("EventControllerIntegrationTest-EREPAY")).isEqualTo(3);
    }

    @Test
    void duplicatePushReturnsExistingVoucher() throws Exception {
        postEvent("EventControllerIntegrationTest-E002", "DISBURSED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"));
        postEvent("EventControllerIntegrationTest-E002", "DISBURSED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.voucherNo").isNotEmpty());

        assertThat(eventCount("EventControllerIntegrationTest-E002")).isEqualTo(1);
        assertThat(countForEvent("vch", "EventControllerIntegrationTest-E002")).isEqualTo(1);
    }

    @Test
    void unmatchedEventIsPersistedWithoutVoucher() throws Exception {
        postEvent("EventControllerIntegrationTest-E003", "REPAY_REVERSAL")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NOT_MATCHED"))
                .andExpect(jsonPath("$.data.voucherNo").value(""));

        assertThat(eventStatus("EventControllerIntegrationTest-E003")).isEqualTo("NOT_MATCHED");
        assertThat(countForEvent("vch", "EventControllerIntegrationTest-E003")).isZero();
    }

    @Test
    void missingAmountItemFailsWithoutVoucher() throws Exception {
        postAmounts("EventControllerIntegrationTest-E004", "DISBURSED",
                "[{\"item\":\"FEE\",\"amount\":1.00}]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"))
                .andExpect(jsonPath("$.data.errorMsg",
                        org.hamcrest.Matchers.containsString("缺少模板需要的金额项")));

        assertThat(eventStatus("EventControllerIntegrationTest-E004")).isEqualTo("FAILED");
        assertThat(countForEvent("vch", "EventControllerIntegrationTest-E004")).isZero();
    }

    @Test
    void unbalancedTemplateFailsWithoutVoucher() throws Exception {
        postEvent("EventControllerIntegrationTest-E005", "COMMENCED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"))
                .andExpect(jsonPath("$.data.errorMsg")
                        .value(org.hamcrest.Matchers.containsString("借贷不平衡")));

        assertThat(eventStatus("EventControllerIntegrationTest-E005")).isEqualTo("FAILED");
        assertThat(countForEvent("vch", "EventControllerIntegrationTest-E005")).isZero();
    }

    @Test
    void failedEventIsReprocessedWithNewContent() throws Exception {
        postAmounts("EventControllerIntegrationTest-E010", "DISBURSED",
                "[{\"item\":\"FEE\",\"amount\":1.00}]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"));
        postEvent("EventControllerIntegrationTest-E010", "DISBURSED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.voucherNo").isNotEmpty());

        assertThat(eventStatus("EventControllerIntegrationTest-E010")).isEqualTo("GENERATED");
        assertThat(jdbcTemplate.queryForObject("""
                SELECT CAST(amounts_json AS CHAR) FROM biz_event
                WHERE source_event_no = ?
                """, String.class, "EventControllerIntegrationTest-E010"))
                .contains("PRINCIPAL");
        assertThat(countForEvent("vch", "EventControllerIntegrationTest-E010")).isEqualTo(1);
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
        postEvent("EventControllerIntegrationTest-E006", "DISBURSED", "NOPE")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BOOK_NOT_FOUND"));
    }

    @Test
    void refEventNoRejected() throws Exception {
        mockMvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tenantCode": "T001",
                                  "sourceSystem": "loan-core",
                                  "sourceEventNo": "EventControllerIntegrationTest-E007",
                                  "bizModel": "LOAN",
                                  "eventType": "DISBURSED",
                                  "bookCode": "MOCK001",
                                  "bizDate": "2026-12-07",
                                  "amounts": [{"item":"PRINCIPAL","amount":100.00}],
                                  "dimensions": [{"code":"PRODUCT","valueCode":"P01",
                                                  "valueName":"个人消费贷"}],
                                  "refEventNo": "X"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void unknownEventTypeRejected() throws Exception {
        mockMvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tenantCode": "T001",
                                  "sourceSystem": "loan-core",
                                  "sourceEventNo": "EventControllerIntegrationTest-EUNKNOWN",
                                  "bizModel": "LOAN",
                                  "eventType": "UNKNOWN",
                                  "bookCode": "MOCK001",
                                  "bizDate": "2026-12-07",
                                  "amounts": [{"item":"PRINCIPAL","amount":100.00}]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void unknownTenantReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tenantCode": "T999",
                                  "sourceSystem": "loan-core",
                                  "sourceEventNo": "EventControllerIntegrationTest-E008",
                                  "bizModel": "LOAN",
                                  "eventType": "DISBURSED",
                                  "bookCode": "MOCK001",
                                  "bizDate": "2026-12-07",
                                  "amounts": [{"item":"PRINCIPAL","amount":100.00}],
                                  "dimensions": [{"code":"PRODUCT","valueCode":"P01",
                                                  "valueName":"个人消费贷"}]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
    }

    @Test
    void missingQueryParameterReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/events/E-001").param("tenantCode", "T001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void tenantIsolationHidesOtherTenantEvent() throws Exception {
        createTenantBook("ET-T002", "ET-MOCK002");

        postTenantAmounts("EventControllerIntegrationTest-EISO", "ET-T002",
                "REPAY_REVERSAL", "ET-MOCK002",
                "[{\"item\":\"PRINCIPAL\",\"amount\":100.00}]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NOT_MATCHED"));

        mockMvc.perform(get("/api/v1/events/EventControllerIntegrationTest-EISO")
                        .param("sourceSystem", "loan-core")
                        .param("tenantCode", "ET-T002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NOT_MATCHED"));

        mockMvc.perform(get("/api/v1/events/EventControllerIntegrationTest-EISO")
                        .param("sourceSystem", "loan-core")
                        .param("tenantCode", "T001"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
    }

    @Test
    void listAndDetailExposeCodeWithChineseDescription() throws Exception {
        postEvent("EventControllerIntegrationTest-ELIST", "DISBURSED")
                .andExpect(status().isOk());
        String token = login("tenant-admin", "admin123");

        mockMvc.perform(get("/api/v1/events")
                        .header("Authorization", token)
                        .param("page", "1")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.items[0].bizModel").value("LOAN"))
                .andExpect(jsonPath("$.data.items[0].bizModelDesc").value("贷款"))
                .andExpect(jsonPath("$.data.items[0].eventType").value("DISBURSED"))
                .andExpect(jsonPath("$.data.items[0].eventTypeDesc").value("放款"));

        Long eventId = jdbcTemplate.queryForObject(
                "SELECT id FROM biz_event WHERE source_event_no = ?",
                Long.class, "EventControllerIntegrationTest-ELIST");
        mockMvc.perform(get("/api/v1/events/by-id/" + eventId)
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bizModelDesc").value("贷款"))
                .andExpect(jsonPath("$.data.eventTypeDesc").value("放款"))
                .andExpect(jsonPath("$.data.amounts[0].item").value("PRINCIPAL"));
    }

    @Test
    void eventReadApisRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/events"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mockMvc.perform(get("/api/v1/events/by-id/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void eventListRequiresViewPermission() throws Exception {
        String token = login("platform-admin", "admin123");
        mockMvc.perform(get("/api/v1/events")
                        .header("Authorization", token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void eventListFiltersBySourceEventNo() throws Exception {
        postEvent("EventControllerIntegrationTest-EFILTER-A", "DISBURSED");
        postEvent("EventControllerIntegrationTest-EFILTER-B", "DISBURSED");
        String token = login("tenant-admin", "admin123");

        mockMvc.perform(get("/api/v1/events")
                        .header("Authorization", token)
                        .param("sourceEventNo", "EFILTER-A")
                        .param("page", "1")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].sourceEventNo")
                        .value("EventControllerIntegrationTest-EFILTER-A"));
    }

    @Test
    void eventOptionsExposeEnumMetadata() throws Exception {
        String token = login("tenant-admin", "admin123");
        mockMvc.perform(get("/api/v1/event-options")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bizModels.length()").value(2))
                .andExpect(jsonPath("$.data.bizModels[0].code").value("LOAN"))
                .andExpect(jsonPath("$.data.bizModels[0].desc").value("贷款"))
                .andExpect(jsonPath("$.data.eventTypes.length()").value(5));
    }

    @Test
    void voucherNumberCrossesFiveDigitsWithoutLexicalCollision() throws Exception {
        jdbcTemplate.update("""
                INSERT IGNORE INTO vch
                    (tenant_id, acct_book_id, event_id, template_id, source_type, voucher_no,
                     voucher_word, posting_date, total_debit, total_credit, entry_count, status)
                VALUES (1, 1, 999999, 1, 'AUTO', '记-202612-9999', '记', '2026-12-07',
                        1.00, 1.00, 1, 'GENERATED')
                """);

        postEvent("EventControllerIntegrationTest-E9999", "DISBURSED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.voucherNo").value("记-202612-10000"));
    }

    private ResultActions postEvent(String eventNo, String eventType) throws Exception {
        return postEvent(eventNo, eventType, "MOCK001");
    }

    private ResultActions postEvent(String eventNo, String eventType, String bookCode)
            throws Exception {
        return postAmounts(eventNo, eventType, bookCode,
                "[{\"item\":\"PRINCIPAL\",\"amount\":100.00}]");
    }

    private void createTenantBook(String tenantCode, String bookCode) throws Exception {
        String platformToken = login("platform-admin", "admin123");
        MvcResult createdTenant = mockMvc.perform(post("/api/v1/platform/tenants")
                        .header("Authorization", platformToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tenantCode":"%s","tenantName":"隔离租户",
                                 "adminUsername":"%s-admin","adminPassword":"Admin12345",
                                 "adminRealName":"隔离管理员"}
                                """.formatted(tenantCode, tenantCode)))
                .andExpect(status().isOk())
                .andReturn();
        String tenantToken = login(tenantCode + "-admin", "Admin12345");
        MvcResult createdBook = mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"%s","bookName":"隔离账套","targetSystem":"MOCK"}
                                """.formatted(bookCode)))
                .andExpect(status().isOk())
                .andReturn();
        com.jayway.jsonpath.JsonPath.<Number>read(
                createdBook.getResponse().getContentAsString(), "$.data.bookId").longValue();
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}"
                                .formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return "Bearer " + com.jayway.jsonpath.JsonPath.read(
                result.getResponse().getContentAsString(), "$.data.accessToken");
    }

    private ResultActions postAmounts(String eventNo, String eventType, String amounts)
            throws Exception {
        return postAmounts(eventNo, eventType, "MOCK001", amounts);
    }

    private ResultActions postAmounts(String eventNo, String eventType, String bookCode,
                                      String amounts) throws Exception {
        return postTenantAmounts(eventNo, "T001", eventType, bookCode, amounts);
    }

    private ResultActions postTenantAmounts(String eventNo, String tenantCode, String eventType,
                                            String bookCode, String amounts) throws Exception {
        return mockMvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "tenantCode": "%s",
                          "sourceSystem": "loan-core",
                          "sourceEventNo": "%s",
                          "bizModel": "LOAN",
                          "eventType": "%s",
                          "bookCode": "%s",
                          "bizDate": "2026-12-07",
                          "amounts": %s,
                          "dimensions": [{"code": "PRODUCT", "valueCode": "P01",
                                          "valueName": "个人消费贷"}]
                        }
                        """.formatted(tenantCode, eventNo, eventType, bookCode, amounts)));
    }

    private String eventStatus(String eventNo) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM biz_event WHERE source_event_no = ?", String.class, eventNo);
    }

    private Integer eventCount(String eventNo) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM biz_event WHERE source_event_no = ?", Integer.class, eventNo);
    }

    private Integer countForEvent(String table, String eventNo) {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM %s
                WHERE event_id = (SELECT id FROM biz_event WHERE source_event_no = ?)
                """.formatted(table), Integer.class, eventNo);
    }

    private Integer countEntries(String eventNo) {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM vch_entry WHERE voucher_id IN
                (SELECT id FROM vch WHERE event_id =
                 (SELECT id FROM biz_event WHERE source_event_no = ?))
                """, Integer.class, eventNo);
    }

    private Integer countTasks(String eventNo) {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM push_task WHERE voucher_id IN
                (SELECT id FROM vch WHERE event_id =
                 (SELECT id FROM biz_event WHERE source_event_no = ?))
                """, Integer.class, eventNo);
    }
}

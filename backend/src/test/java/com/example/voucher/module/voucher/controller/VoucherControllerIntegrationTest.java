package com.example.voucher.module.voucher.controller;

import com.example.voucher.testutil.MysqlContainerSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class VoucherControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void listAndDetailReturnVoucherWithPushStatus() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        postDisbursed("VoucherControllerIntegrationTest-E001");
        Long voucherId = jdbcTemplate.queryForObject("""
                SELECT v.id FROM vch v
                JOIN biz_event e ON e.id = v.event_id
                WHERE e.source_event_no = ?
                """, Long.class, "VoucherControllerIntegrationTest-E001");

        mockMvc.perform(get("/api/v1/vouchers")
                        .header("Authorization", token)
                        .param("bookCode", "MOCK001")
                        .param("page", "1")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").isNumber())
                .andExpect(jsonPath("$.data.items[0].voucherNo").isNotEmpty())
                .andExpect(jsonPath("$.data.items[0].pushStatus").value("PENDING"));

        mockMvc.perform(get("/api/v1/vouchers/{id}", voucherId)
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookCode").value("MOCK001"))
                .andExpect(jsonPath("$.data.entries.length()").value(2))
                .andExpect(jsonPath("$.data.entries[0].side").value("DEBIT"))
                .andExpect(jsonPath("$.data.pushStatus").value("PENDING"));
    }

    private void postDisbursed(String eventNo) throws Exception {
        mockMvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tenantCode": "T001",
                                  "sourceSystem": "loan-core",
                                  "sourceEventNo": "%s",
                                  "bizModel": "LOAN",
                                  "eventType": "DISBURSED",
                                  "bookCode": "MOCK001",
                                  "bizDate": "2026-12-09",
                                  "amounts": [{"item":"PRINCIPAL","amount":100.00}],
                                  "dimensions": [{"code":"PRODUCT","valueCode":"P01",
                                                  "valueName":"个人消费贷"}]
                                }
                                """.formatted(eventNo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"));
    }

    private String bearer(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}"
                                .formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return "Bearer " + JsonPath.read(result.getResponse().getContentAsString(),
                "$.data.accessToken");
    }
}

package com.example.voucher.module.template.controller;

import com.example.voucher.testutil.MysqlContainerSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class TrialControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publishedTemplateTrialBalances() throws Exception {
        String token = bearer("tenant-admin", "admin123");

        mockMvc.perform(post("/api/v1/templates/1/trial")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookId":1,"bizDate":"2026-12-08",
                                 "amounts":{"PRINCIPAL":100.00},
                                 "dimensions":[{"code":"PRODUCT","valueCode":"P01",
                                                "valueName":"消费贷"}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("BALANCED"))
                .andExpect(jsonPath("$.data.totalDebit").value(100.00))
                .andExpect(jsonPath("$.data.totalCredit").value(100.00));
    }

    private String bearer(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}"
                                .formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return "Bearer " + JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken");
    }
}

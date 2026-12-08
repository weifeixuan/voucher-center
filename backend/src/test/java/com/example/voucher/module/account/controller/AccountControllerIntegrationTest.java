package com.example.voucher.module.account.controller;

import com.example.voucher.testutil.MysqlContainerSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class AccountControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void accountAndRouteCrudWithBatchImport() throws Exception {
        String token = bearer("tenant-admin", "admin123");

        MvcResult account = mockMvc.perform(post("/api/v1/books/1/accounts")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountCode":"AccountControllerTest-6001",
                                 "accountName":"手续费支出","balanceDirection":"DEBIT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountId").isNotEmpty())
                .andReturn();
        long accountId = JsonPath.<Number>read(account.getResponse().getContentAsString(),
                "$.data.accountId").longValue();

        mockMvc.perform(post("/api/v1/books/1/accounts/import")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accounts":[
                                  {"accountCode":"AccountControllerTest-6002",
                                   "accountName":"服务费","balanceDirection":"DEBIT"}
                                ]}
                                """))
                .andExpect(status().isOk());

        MvcResult route = mockMvc.perform(post("/api/v1/books/1/routes")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"routeDimCode":"CHANNEL","dimValueCode":"AccountControllerTest-C01",
                                 "accountCode":"AccountControllerTest-6001"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.routeId").isNotEmpty())
                .andReturn();
        long routeId = JsonPath.<Number>read(route.getResponse().getContentAsString(),
                "$.data.routeId").longValue();

        List<String> accountCodes = listAccountCodes(token);
        assertThat(accountCodes).as("created account").contains("AccountControllerTest-6001");
        assertThat(accountCodes).as("imported account").contains("AccountControllerTest-6002");
        assertThat(listRouteIds(token)).as("created route").contains(routeId);
    }

    private List<String> listAccountCodes(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/books/1/accounts")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data[*].accountCode");
    }

    private List<Long> listRouteIds(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/books/1/routes")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.<List<Object>>read(result.getResponse().getContentAsString(),
                        "$.data[*].id").stream()
                .map(value -> ((Number) value).longValue())
                .toList();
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

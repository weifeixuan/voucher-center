package com.example.voucher.module.tenant.controller;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class PlatformTenantControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void platformAdminCreatesTenantAndFirstAdminLogsIn() throws Exception {
        String token = bearer("platform-admin", "admin123");

        mockMvc.perform(post("/api/v1/platform/tenants").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tenantCode":"PT-T100",
                                 "tenantName":"新租户","adminUsername":"PtTest-admin",
                                 "adminPassword":"Admin12345","adminRealName":"新租户管理员"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenantId").isNotEmpty());

        mockMvc.perform(post("/api/v1/platform/tenants").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tenantCode":"PT-T100",
                                 "tenantName":"重复租户","adminUsername":"PtTest-admin-2",
                                 "adminPassword":"Admin12345","adminRealName":"重复管理员"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TENANT_CODE_EXISTS"));

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"PtTest-admin",
                                 "password":"Admin12345"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenantId").isNotEmpty())
                .andExpect(jsonPath("$.data.mustChangePassword").value(true));
    }

    @Test
    void tenantIsolationHidesOtherTenantBooks() throws Exception {
        String platformToken = bearer("platform-admin", "admin123");

        mockMvc.perform(post("/api/v1/platform/tenants").header("Authorization", platformToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tenantCode":"PT-T200",
                                 "tenantName":"隔离租户",
                                 "adminUsername":"PtTest-admin-200",
                                 "adminPassword":"Admin12345","adminRealName":"隔离管理员"}
                                """))
                .andExpect(status().isOk());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"PtTest-admin-200",
                                 "password":"Admin12345"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String tenantToken = "Bearer " + JsonPath.read(
                login.getResponse().getContentAsString(), "$.data.accessToken");

        MvcResult book = mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"PT-T200-BOOK","bookName":"隔离账套",
                                 "targetSystem":"MOCK"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long bookId = JsonPath.<Number>read(book.getResponse().getContentAsString(),
                "$.data.bookId").longValue();

        String t001Token = bearer("tenant-admin", "admin123");
        assertThat(listBookIds(t001Token)).as("other tenant book hidden").doesNotContain(bookId);
    }

    @Test
    void tenantAdminCannotManagePlatformTenants() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        mockMvc.perform(get("/api/v1/platform/tenants").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void tenantListSupportsPaginationFilterAndStatusChanges() throws Exception {
        String token = bearer("platform-admin", "admin123");

        mockMvc.perform(get("/api/v1/platform/tenants").header("Authorization", token)
                        .param("page", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));

        mockMvc.perform(post("/api/v1/platform/tenants").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tenantCode":"PT-T300","tenantName":"分页租户",
                                 "adminUsername":"PtTest-admin-300",
                                 "adminPassword":"Admin12345","adminRealName":"分页管理员"}
                                """))
                .andExpect(status().isOk());

        MvcResult page = mockMvc.perform(get("/api/v1/platform/tenants")
                        .header("Authorization", token)
                        .param("tenantCode", "PT-T300")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(2))
                .andExpect(jsonPath("$.data.items[0].status").value("ENABLED"))
                .andReturn();
        long tenantId = JsonPath.<Number>read(page.getResponse().getContentAsString(),
                "$.data.items[0].id").longValue();

        MvcResult tenantLogin = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"PtTest-admin-300","password":"Admin12345"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String oldTenantToken = "Bearer " + JsonPath.read(
                tenantLogin.getResponse().getContentAsString(), "$.data.accessToken");

        mockMvc.perform(put("/api/v1/platform/tenants/{id}/status", tenantId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"PtTest-admin-300","password":"Admin12345"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TENANT_DISABLED"));

        mockMvc.perform(get("/api/v1/books").header("Authorization", oldTenantToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TENANT_DISABLED"));

        mockMvc.perform(get("/api/v1/platform/tenants").header("Authorization", token)
                        .param("tenantCode", "PT-T300"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].status").value("DISABLED"));
    }

    private List<Long> listBookIds(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/books").header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.<List<Object>>read(result.getResponse().getContentAsString(),
                        "$.data.items[*].id").stream()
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

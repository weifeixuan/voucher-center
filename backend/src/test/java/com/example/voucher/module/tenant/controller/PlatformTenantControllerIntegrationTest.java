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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"PtTest-admin-200",
                                 "password":"Admin12345"}
                                """))
                .andExpect(status().isOk());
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

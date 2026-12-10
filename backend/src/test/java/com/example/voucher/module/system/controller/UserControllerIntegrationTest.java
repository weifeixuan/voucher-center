package com.example.voucher.module.system.controller;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class UserControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void userLifecycleCreateDisableResetPassword() throws Exception {
        String token = bearer("tenant-admin", "admin123");

        MvcResult created = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"UserControllerTest-operator","realName":"业务操作员",
                                 "password":"Init12345","roleIds":[1]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").isNotEmpty())
                .andReturn();
        long userId = JsonPath.<Number>read(created.getResponse().getContentAsString(),
                "$.data.userId").longValue();
        assertThat(userId).as("created user id").isPositive();

        mockMvc.perform(put("/api/v1/users/{id}/roles", userId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleIds\":[1]}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", token)
                        .param("username", "UserControllerTest-operator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].roles[0].roleCode").value("TENANT_ADMIN"));

        mockMvc.perform(post("/api/v1/users/{id}/reset-password", userId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"Reset12345\"}"))
                .andExpect(status().isOk());

        postLogin("UserControllerTest-operator", "Reset12345")
                .andExpect(jsonPath("$.data.mustChangePassword").value(true));

        mockMvc.perform(put("/api/v1/users/{id}/status", userId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk());

        postLogin("UserControllerTest-operator", "Reset12345")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void userRejectsDuplicateUsername() throws Exception {
        String token = bearer("tenant-admin", "admin123");

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"UserControllerTest-dup","realName":"重复用户",
                                 "password":"Init12345","roleIds":[1]}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"UserControllerTest-dup","realName":"重复用户",
                                 "password":"Init12345","roleIds":[1]}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_EXISTS"));
    }

    @Test
    void userRejectsInvalidStatus() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        MvcResult created = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"UserControllerTest-status","realName":"状态用户",
                                 "password":"Init12345","roleIds":[1]}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long userId = JsonPath.<Number>read(created.getResponse().getContentAsString(),
                "$.data.userId").longValue();
        mockMvc.perform(put("/api/v1/users/{id}/status", userId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNKNOWN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void userListSupportsPagination() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        mockMvc.perform(get("/api/v1/users").header("Authorization", token)
                        .param("page", "1")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.items.length()").value(1));
    }

    @Test
    void userListRejectsInvalidSize() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        mockMvc.perform(get("/api/v1/users").header("Authorization", token)
                        .param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    private org.springframework.test.web.servlet.ResultActions postLogin(String username,
                                                                          String password)
            throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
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

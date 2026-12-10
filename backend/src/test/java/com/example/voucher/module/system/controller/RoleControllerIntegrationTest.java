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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class RoleControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void roleCreateAndBuiltInRoleProtected() throws Exception {
        String token = bearer("tenant-admin", "admin123");

        MvcResult created = mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roleCode":"RoleControllerTest-OPERATOR","roleName":"操作员",
                                 "remark":"只读角色"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleId").isNotEmpty())
                .andReturn();
        long roleId = JsonPath.<Number>read(created.getResponse().getContentAsString(),
                "$.data.roleId").longValue();

        mockMvc.perform(put("/api/v1/roles/{id}/permissions", 1)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissions\":[\"book:manage\"]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));

        assertThat(listRoleIds(token)).as("created role visible").contains(roleId);
    }

    @Test
    void roleListRejectsInvalidSize() throws Exception {
        String token = bearer("tenant-admin", "admin123");

        mockMvc.perform(get("/api/v1/roles").header("Authorization", token)
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void roleRejectsDuplicateCode() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roleCode":"RoleControllerTest-DUP","roleName":"重复角色"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roleCode":"RoleControllerTest-DUP","roleName":"重复角色"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROLE_CODE_EXISTS"));
    }

    @Test
    void rolePermissionsCanBeReplaced() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        MvcResult created = mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roleCode":"RoleControllerTest-PERM","roleName":"权限角色"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long roleId = JsonPath.<Number>read(created.getResponse().getContentAsString(),
                "$.data.roleId").longValue();

        mockMvc.perform(put("/api/v1/roles/{id}/permissions", roleId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissions\":[\"book:view\",\"account:view\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/roles").header("Authorization", token)
                        .param("roleCode", "RoleControllerTest-PERM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].permissions.length()").value(2));
    }

    @Test
    void tenantAdminCannotGrantPlatformPermission() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        MvcResult created = mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roleCode":"RoleControllerTest-PLATFORM","roleName":"越权角色"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long roleId = JsonPath.<Number>read(created.getResponse().getContentAsString(),
                "$.data.roleId").longValue();

        mockMvc.perform(put("/api/v1/roles/{id}/permissions", roleId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissions\":[\"platform:tenant:manage\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    private List<Long> listRoleIds(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/roles").header("Authorization", token))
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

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
                                 "accountName":"手续费支出"}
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
                                   "accountName":"服务费"}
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

    @Test
    void accountReferencedByRouteCannotBeDeleted() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        long accountId = createAccount(token, 1, "AccountControllerTest-6101", "路由引用科目");
        long routeId = createRoute(token, 1, "AccountControllerTest-DIM01",
                "AccountControllerTest-6101");

        mockMvc.perform(delete("/api/v1/books/1/accounts/{id}", accountId)
                        .header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));

        mockMvc.perform(delete("/api/v1/books/1/routes/{id}", routeId)
                        .header("Authorization", token))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/books/1/accounts/{id}", accountId)
                        .header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    void accountReferencedByTemplateCannotBeDeleted() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        mockMvc.perform(delete("/api/v1/books/1/accounts/{id}", 1)
                        .header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    @Test
    void routeOperationsAreScopedToBook() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        long bookId = createBook(token, "AccountControllerTest-BOOK2", "路由隔离账套");
        createAccount(token, bookId, "AccountControllerTest-6201", "隔离账套科目");
        long routeId = createRoute(token, bookId, "AccountControllerTest-DIM02",
                "AccountControllerTest-6201");

        mockMvc.perform(put("/api/v1/books/1/routes/{id}", routeId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"routeDimCode":"PRODUCT","dimValueCode":"wrong-book",
                                 "accountCode":"1001"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"));

        mockMvc.perform(delete("/api/v1/books/1/routes/{id}", routeId)
                        .header("Authorization", token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"));

        mockMvc.perform(delete("/api/v1/books/{bookId}/routes/{id}", bookId, routeId)
                        .header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    void routeDimensionIsUniqueAndEditable() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        createAccount(token, 1, "AccountControllerTest-6401", "路由科目一");
        createAccount(token, 1, "AccountControllerTest-6402", "路由科目二");
        long routeId = createRoute(token, 1, "AccountControllerTest-DIM03",
                "AccountControllerTest-6401");

        mockMvc.perform(post("/api/v1/books/1/routes")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"routeDimCode":"PRODUCT",
                                 "dimValueCode":"AccountControllerTest-DIM03",
                                 "accountCode":"AccountControllerTest-6402"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROUTE_EXISTS"));

        mockMvc.perform(put("/api/v1/books/1/routes/{id}", routeId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"routeDimCode":"CHANNEL",
                                 "dimValueCode":"AccountControllerTest-DIM04",
                                 "accountCode":"AccountControllerTest-6402"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/books/1/routes").header("Authorization", token)
                        .param("routeDimCode", "CHANNEL")
                        .param("dimValueCode", "AccountControllerTest-DIM04"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value(routeId))
                .andExpect(jsonPath("$.data.items[0].accountCode")
                        .value("AccountControllerTest-6402"));
    }

    @Test
    void accountListRejectsInvalidPage() throws Exception {
        String token = bearer("tenant-admin", "admin123");

        mockMvc.perform(get("/api/v1/books/1/accounts")
                        .header("Authorization", token)
                        .param("accountCode", "AccountControllerTest-")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void accountListSupportsPagination() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        mockMvc.perform(get("/api/v1/books/1/accounts")
                        .header("Authorization", token)
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(2))
                .andExpect(jsonPath("$.data.items.length()").value(2));
    }

    @Test
    void viewOnlyRoleCanReadButCannotWriteAccounts() throws Exception {
        String adminToken = bearer("tenant-admin", "admin123");
        long roleId = createRole(adminToken, "AccountControllerTest-VIEWER", "只读科目");
        replacePermissions(adminToken, roleId, "account:view", "route:view");
        createUser(adminToken, "AccountControllerTest-viewer", "AccountControllerTest-VIEWER");
        String viewerToken = bearer("AccountControllerTest-viewer", "Init12345");

        mockMvc.perform(get("/api/v1/books/1/accounts")
                        .header("Authorization", viewerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/books/1/accounts")
                        .header("Authorization", viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountCode":"AccountControllerTest-6301",
                                 "accountName":"不应创建"}
                                """))
                .andExpect(status().isForbidden());
    }

    private long createAccount(String token, long bookId, String code, String name)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/books/{bookId}/accounts", bookId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountCode":"%s","accountName":"%s"}
                                """.formatted(code, name)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(),
                "$.data.accountId").longValue();
    }

    private long createRoute(String token, long bookId, String dimValue, String accountCode)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/books/{bookId}/routes", bookId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"routeDimCode":"PRODUCT","dimValueCode":"%s",
                                 "accountCode":"%s"}
                                """.formatted(dimValue, accountCode)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(),
                "$.data.routeId").longValue();
    }

    private long createBook(String token, String code, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"%s","bookName":"%s","targetSystem":"MOCK"}
                                """.formatted(code, name)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(),
                "$.data.bookId").longValue();
    }

    private long createRole(String token, String code, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roleCode":"%s","roleName":"%s"}
                                """.formatted(code, name)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(),
                "$.data.roleId").longValue();
    }

    private void replacePermissions(String token, long roleId, String... permissions)
            throws Exception {
        String body = java.util.Arrays.stream(permissions)
                .map(value -> "\"" + value + "\"")
                .collect(java.util.stream.Collectors.joining(",", "{\"permissions\":[", "]}"));
        mockMvc.perform(put("/api/v1/roles/{id}/permissions", roleId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());
    }

    private void createUser(String token, String username, String roleCode) throws Exception {
        MvcResult roles = mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", token).param("roleCode", roleCode))
                .andExpect(status().isOk())
                .andReturn();
        long roleId = JsonPath.<Number>read(roles.getResponse().getContentAsString(),
                "$.data.items[0].id").longValue();
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","realName":"只读用户",
                                 "password":"Init12345","roleIds":[%d]}
                                """.formatted(username, roleId)))
                .andExpect(status().isOk());
    }

    private List<String> listAccountCodes(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/books/1/accounts")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(),
                "$.data.items[*].accountCode");
    }

    private List<Long> listRouteIds(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/books/1/routes")
                        .header("Authorization", token))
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

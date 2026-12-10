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

import static org.hamcrest.Matchers.contains;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class BookControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void bookCrudAndDuplicateCodeRejected() throws Exception {
        String token = bearer("tenant-admin", "admin123");

        MvcResult created = mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"BookControllerTest-BOOK","bookName":"账套A",
                                 "targetSystem":"MOCK"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookId").isNotEmpty())
                .andReturn();
        long bookId = JsonPath.<Number>read(created.getResponse().getContentAsString(),
                "$.data.bookId").longValue();

        mockMvc.perform(post("/api/v1/books").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"BookControllerTest-BOOK","bookName":"重复账套",
                                 "targetSystem":"MOCK"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOK_CODE_EXISTS"));

        assertThat(listBookIds(token)).as("created book visible").contains(bookId);
        assertThat(listBookIds(token)).as("seed book visible").isNotEmpty();
    }

    @Test
    void bookOptionsExposeCodesAndDescriptions() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        mockMvc.perform(get("/api/v1/books/options").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.targetSystems[?(@.code == 'MOCK')].desc")
                        .value(contains("模拟下游")));
    }

    @Test
    void bookListRejectsInvalidPaginationAndTargetSystem() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        mockMvc.perform(get("/api/v1/books").header("Authorization", token)
                        .param("page", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));

        mockMvc.perform(post("/api/v1/books").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"BookControllerTest-INVALID","bookName":"非法平台",
                                 "targetSystem":"UNKNOWN"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void bookUpdateValidatesTargetSystemAndStatus() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        MvcResult created = mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"BookControllerTest-UPDATE","bookName":"待更新账套",
                                 "targetSystem":"MOCK"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long bookId = JsonPath.<Number>read(created.getResponse().getContentAsString(),
                "$.data.bookId").longValue();

        mockMvc.perform(put("/api/v1/books/{id}", bookId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"BookControllerTest-UPDATE","bookName":"待更新账套",
                                 "targetSystem":"MOCK","status":"INVALID"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));

        mockMvc.perform(put("/api/v1/books/{id}", bookId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"BookControllerTest-UPDATE","bookName":"已更新账套",
                                 "targetSystem":"YONYOU_NC","status":"DISABLED"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/books").header("Authorization", token)
                        .param("bookCode", "BookControllerTest-UPDATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].bookName").value("已更新账套"))
                .andExpect(jsonPath("$.data.items[0].targetSystemDesc").value("用友 NC"))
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

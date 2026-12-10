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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class TemplateControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void templateDraftPublishDisableNewVersion() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        String code = "TemplateControllerTest-TRIAL";

        MvcResult created = mockMvc.perform(post("/api/v1/templates")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"templateCode":"%s","templateName":"试用模板",
                                 "bizModelCode":"LOAN","eventTypeCode":"COMMENCED","voucherWord":"记",
                                 "acctBookId":1,
                                 "priority":5,"summaryTemplate":"试用",
                                 "matchConditions":[{"code":"PRODUCT","values":["P01"]}],
                                 "rules":[
                                   {"ruleCode":"R1","lineNo":1,"side":"DEBIT",
                                    "subjectSourceType":"FIXED","accountCode":"1001",
                                    "amountSourceType":"ITEM","amountItemCode":"PRINCIPAL",
                                    "skipIfZero":true},
                                   {"ruleCode":"R2","lineNo":2,"side":"CREDIT",
                                    "subjectSourceType":"FIXED","accountCode":"2001",
                                    "amountSourceType":"ITEM","amountItemCode":"PRINCIPAL",
                                    "skipIfZero":true}
                                 ]}
                                """.formatted(code)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.templateId").isNotEmpty())
                .andReturn();
        long templateId = JsonPath.<Number>read(created.getResponse().getContentAsString(),
                "$.data.templateId").longValue();

        mockMvc.perform(post("/api/v1/templates/{id}/publish", templateId)
                        .header("Authorization", token))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/templates/{id}", templateId)
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"templateCode":"%s","templateName":"改名",
                                 "bizModelCode":"LOAN","eventTypeCode":"COMMENCED","voucherWord":"记",
                                 "priority":1,"rules":[
                                   {"ruleCode":"R1","lineNo":1,"side":"DEBIT",
                                    "subjectSourceType":"FIXED","accountCode":"1001",
                                    "amountSourceType":"ITEM","amountItemCode":"PRINCIPAL",
                                    "skipIfZero":true}
                                 ]}
                                """.formatted(code)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));

        MvcResult version = mockMvc.perform(
                        post("/api/v1/templates/{id}/new-version", templateId)
                                .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.templateId").isNotEmpty())
                .andReturn();
        long newTemplateId = JsonPath.<Number>read(version.getResponse().getContentAsString(),
                "$.data.templateId").longValue();

        mockMvc.perform(get("/api/v1/templates/{id}", newTemplateId)
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.version").value(2));

        mockMvc.perform(post("/api/v1/templates/{id}/disable", templateId)
                        .header("Authorization", token))
                .andExpect(status().isOk());

        assertThat(templateId).as("created template").isPositive();
        assertThat(newTemplateId).as("new version template").isPositive();
    }

    @Test
    void templateListSupportsPaginationFiltersAndValidation() throws Exception {
        String token = bearer("tenant-admin", "admin123");

        mockMvc.perform(get("/api/v1/templates").header("Authorization", token)
                        .param("status", "PUBLISHED")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(5))
                .andExpect(jsonPath("$.data.items[0].bizModelDesc").isNotEmpty())
                .andExpect(jsonPath("$.data.items[0].eventTypeDesc").isNotEmpty());

        mockMvc.perform(get("/api/v1/templates").header("Authorization", token)
                        .param("page", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));

        mockMvc.perform(post("/api/v1/templates")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"templateCode":"TemplateControllerTest-INVALID",
                                 "templateName":"非法模板","bizModelCode":"LOAN",
                                 "eventTypeCode":"COMMENCED","voucherWord":"记","acctBookId":1,
                                 "rules":[{"ruleCode":"R1","lineNo":1,"side":"DEBIT",
                                   "subjectSourceType":"FIXED","accountCode":"1001",
                                   "amountSourceType":"ITEM","skipIfZero":true}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void onlyOnePublishedVersionPerTemplateCode() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        String code = "TemplateControllerTest-SINGLE";
        long first = createDraft(token, code);
        mockMvc.perform(post("/api/v1/templates/{id}/publish", first)
                        .header("Authorization", token))
                .andExpect(status().isOk());

        long second = createDraft(token, code);
        mockMvc.perform(post("/api/v1/templates/{id}/publish", second)
                        .header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    private long createDraft(String token, String code) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/templates")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"templateCode":"%s","templateName":"单发布模板",
                                 "bizModelCode":"LOAN","eventTypeCode":"COMMENCED",
                                 "voucherWord":"记","acctBookId":1,
                                 "rules":[
                                   {"ruleCode":"R1","lineNo":1,"side":"DEBIT",
                                    "subjectSourceType":"FIXED","accountCode":"1001",
                                    "amountSourceType":"ITEM","amountItemCode":"PRINCIPAL"},
                                   {"ruleCode":"R2","lineNo":2,"side":"CREDIT",
                                    "subjectSourceType":"FIXED","accountCode":"2001",
                                    "amountSourceType":"ITEM","amountItemCode":"PRINCIPAL"}
                                 ]}
                                """.formatted(code)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(),
                "$.data.templateId").longValue();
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

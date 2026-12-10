package com.example.voucher.module.push.controller;

import com.example.voucher.module.push.service.PushTaskApplicationService;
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

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("docker")
@AutoConfigureMockMvc
class PushTaskControllerIntegrationTest extends MysqlContainerSupport {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PushTaskApplicationService pushTaskApplicationService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void eventGeneratesVoucherAndMockPushSucceeds() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        String voucherNo = postDisbursed("PushTaskControllerTest-E001", "T001", "MOCK001");

        assertThat(pushTaskApplicationService.dispatchDueTasks()).isGreaterThanOrEqualTo(1);

        Map<String, Object> task = findTask(token, "SUCCESS", voucherNo);
        assertThat(task.get("extVoucherNo")).isEqualTo(voucherNo);
        assertThat(task.get("extVoucherId")).asString().startsWith("MOCK-");
    }

    @Test
    void manualRetryResetsFailedTaskAndPushSucceeds() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        String voucherNo = postDisbursed("PushTaskControllerTest-E002", "T001", "MOCK001");
        Long taskId = taskId("PushTaskControllerTest-E002");
        jdbcTemplate.update("""
                UPDATE push_task SET status = 'FAILED', attempt_count = 6,
                    error_code = 'DOWNSTREAM_DOWN', error_msg = '模拟失败'
                WHERE id = ?
                """, taskId);

        mockMvc.perform(post("/api/v1/push-tasks/{id}/retry", taskId)
                        .header("Authorization", token))
                .andExpect(status().isOk());

        pushTaskApplicationService.dispatchDueTasks();

        Map<String, Object> task = findTaskById(token, "SUCCESS", taskId);
        assertThat(task.get("extVoucherNo")).isEqualTo(voucherNo);
        assertThat(task.get("errorCode")).isNull();
    }

    @Test
    void timedOutPushingTaskIsRecoveredAndPushed() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        String voucherNo = postDisbursed("PushTaskControllerTest-E003", "T001", "MOCK001");
        Long taskId = taskId("PushTaskControllerTest-E003");
        jdbcTemplate.update("""
                UPDATE push_task SET status = 'PUSHING', attempt_count = 1,
                    last_attempt_time = DATE_SUB(NOW(), INTERVAL 10 MINUTE)
                WHERE id = ?
                """, taskId);

        assertThat(pushTaskApplicationService.recoverTimedOutTasks()).isGreaterThanOrEqualTo(1);
        pushTaskApplicationService.dispatchDueTasks();

        Map<String, Object> task = findTaskById(token, "SUCCESS", taskId);
        assertThat(task.get("extVoucherNo")).isEqualTo(voucherNo);
    }

    @Test
    void timedOutExhaustedTaskBecomesFailed() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        String voucherNo = postDisbursed("PushTaskControllerTest-E005", "T001", "MOCK001");
        Long taskId = taskId("PushTaskControllerTest-E005");
        jdbcTemplate.update("""
                UPDATE push_task SET status = 'PUSHING', attempt_count = 7,
                    last_attempt_time = DATE_SUB(NOW(), INTERVAL 10 MINUTE)
                WHERE id = ?
                """, taskId);

        assertThat(pushTaskApplicationService.recoverTimedOutTasks()).isGreaterThanOrEqualTo(1);
        pushTaskApplicationService.dispatchDueTasks();

        Map<String, Object> task = findTaskById(token, "FAILED", taskId);
        assertThat(task.get("voucherNo")).isEqualTo(voucherNo);
        assertThat(task.get("errorCode")).isEqualTo("RETRY_EXHAUSTED");
    }

    @Test
    void concurrentDispatchClaimsTaskOnce() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        String voucherNo = postDisbursed("PushTaskControllerTest-E006", "T001", "MOCK001");
        Long taskId = taskId("PushTaskControllerTest-E006");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Integer> first = executor.submit(() -> {
                ready.countDown();
                start.await();
                return pushTaskApplicationService.dispatchDueTasks();
            });
            Future<Integer> second = executor.submit(() -> {
                ready.countDown();
                start.await();
                return pushTaskApplicationService.dispatchDueTasks();
            });
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(first.get(30, TimeUnit.SECONDS) + second.get(30, TimeUnit.SECONDS))
                    .isGreaterThanOrEqualTo(1);
        } finally {
            executor.shutdownNow();
        }

        Map<String, Object> task = findTaskById(token, "SUCCESS", taskId);
        assertThat(task.get("voucherNo")).isEqualTo(voucherNo);
        assertThat(task.get("attemptCount")).isEqualTo(1);
    }

    @Test
    void pushTasksAreTenantScoped() throws Exception {
        String otherTenantCode = "PushTaskTenant-T900";
        CreatedTenantBook created = createTenantBook(otherTenantCode, "PushTaskTenant-MOCK900");
        String otherToken = bearer(otherTenantCode + "-admin", "Admin12345");
        jdbcTemplate.update("""
                INSERT INTO vch
                    (id, tenant_id, acct_book_id, event_id, template_id, source_type, voucher_no,
                     voucher_word, posting_date, total_debit, total_credit, entry_count, status)
                VALUES (90001, ?, ?, 90001, 1, 'AUTO', '记-202612-9001', '记', '2026-12-08',
                        1.00, 1.00, 1, 'GENERATED')
                """, created.tenantId(), created.bookId());
        jdbcTemplate.update("""
                INSERT INTO push_task
                    (id, tenant_id, voucher_id, request_no, status, attempt_count)
                VALUES (90001, ?, 90001, '记-202612-9001', 'PENDING', 0)
                """, created.tenantId());

        String defaultTenantToken = bearer("tenant-admin", "admin123");
        List<Map<String, Object>> tasks = listTasks(defaultTenantToken, "PENDING");
        assertThat(tasks).noneMatch(task ->
                "PushTaskTenant-MOCK900".equals(task.get("bookCode")));

        List<Map<String, Object>> otherTasks = listTasks(otherToken, "PENDING");
        assertThat(otherTasks).anyMatch(task ->
                "PushTaskTenant-MOCK900".equals(task.get("bookCode")));
    }

    @Test
    void pushTaskListReturnsPaginationContract() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        postDisbursed("PushTaskControllerTest-EPAGE", "T001", "MOCK001");

        mockMvc.perform(get("/api/v1/push-tasks")
                        .header("Authorization", token)
                        .param("page", "1")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.total").isNumber())
                .andExpect(jsonPath("$.data.items").isArray());
    }

    @Test
    void pushTaskListFiltersByVoucherNo() throws Exception {
        String token = bearer("tenant-admin", "admin123");
        String voucherNo = postDisbursed("PushTaskControllerTest-EVOUCHER", "T001", "MOCK001");

        mockMvc.perform(get("/api/v1/push-tasks")
                        .header("Authorization", token)
                        .param("voucherNo", voucherNo)
                        .param("page", "1")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].voucherNo").value(voucherNo));
    }

    private Map<String, Object> findTask(String token, String status, String voucherNo)
            throws Exception {
        return listTasks(token, status).stream()
                .filter(task -> voucherNo.equals(task.get("voucherNo")))
                .findFirst()
                .orElseThrow();
    }

    private Map<String, Object> findTaskById(String token, String status, Long taskId)
            throws Exception {
        return listTasks(token, status).stream()
                .filter(task -> taskId.equals(((Number) task.get("id")).longValue()))
                .findFirst()
                .orElseThrow();
    }

    private List<Map<String, Object>> listTasks(String token, String status) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/push-tasks")
                        .header("Authorization", token)
                        .param("status", status)
                        .param("page", "1")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.items");
    }

    private Long taskId(String sourceEventNo) {
        return jdbcTemplate.queryForObject("""
                SELECT t.id
                FROM push_task t
                JOIN vch v ON v.id = t.voucher_id
                JOIN biz_event e ON e.id = v.event_id
                WHERE e.source_event_no = ?
                """, Long.class, sourceEventNo);
    }

    private String postDisbursed(String eventNo, String tenantCode, String bookCode)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tenantCode": "%s",
                                  "sourceSystem": "loan-core",
                                  "sourceEventNo": "%s",
                                  "bizModel": "LOAN",
                                  "eventType": "DISBURSED",
                                  "bookCode": "%s",
                                  "bizDate": "2026-12-08",
                                  "amounts": [{"item":"PRINCIPAL","amount":100.00}],
                                  "dimensions": [{"code":"PRODUCT","valueCode":"P01",
                                                  "valueName":"个人消费贷"}]
                                }
                                """.formatted(tenantCode, eventNo, bookCode)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.voucherNo");
    }

    private CreatedTenantBook createTenantBook(String tenantCode, String bookCode) throws Exception {
        String platformToken = bearer("platform-admin", "admin123");
        MvcResult tenantResult = mockMvc.perform(post("/api/v1/platform/tenants")
                        .header("Authorization", platformToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tenantCode":"%s","tenantName":"推送隔离租户",
                                 "adminUsername":"%s-admin","adminPassword":"Admin12345",
                                 "adminRealName":"推送隔离管理员"}
                                """.formatted(tenantCode, tenantCode)))
                .andExpect(status().isOk())
                .andReturn();
        long tenantId = JsonPath.<Number>read(tenantResult.getResponse().getContentAsString(),
                "$.data.tenantId").longValue();
        String tenantToken = bearer(tenantCode + "-admin", "Admin12345");
        MvcResult bookResult = mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookCode":"%s","bookName":"推送隔离账套","targetSystem":"MOCK"}
                                """.formatted(bookCode)))
                .andExpect(status().isOk())
                .andReturn();
        long bookId = JsonPath.<Number>read(bookResult.getResponse().getContentAsString(),
                "$.data.bookId").longValue();
        return new CreatedTenantBook(tenantId, bookId);
    }

    private String bearer(String username, String password) throws Exception {
        return "Bearer " + login(username, password);
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}"
                                .formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken");
    }

    private record CreatedTenantBook(long tenantId, long bookId) {
    }
}

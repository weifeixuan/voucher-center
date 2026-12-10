package com.example.voucher.module.event.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class EventGenerationUseCaseTest {

    private static final TenantBookContext CONTEXT = new TenantBookContext(1L, 10L);

    @Test
    void terminalEventReplaysExistingVoucherWithoutFurtherSteps() {
        EventCommand command = command("E-001");
        StubEventRepository repository = new StubEventRepository(Optional.of(
                new EventRecord(99L, EventStatus.GENERATED, null)));
        EventGenerationUseCase useCase = new EventGenerationUseCase(
                stubGate(), repository, shouldNotRoute(), shouldNotGenerateVoucher(),
                shouldNotRegisterPush());

        EventResult result = useCase.handle(command);

        assertThat(result.status()).isEqualTo(EventStatus.GENERATED);
        assertThat(result.voucherNo()).isEqualTo("V-001");
        assertThat(repository.updateRequestCount).isZero();
        assertThat(repository.updateResultCount).isZero();
    }

    @Test
    void unmatchedRouteMarksEventNotMatched() {
        StubEventRepository repository = new StubEventRepository(Optional.empty());
        EventGenerationUseCase useCase = new EventGenerationUseCase(
                stubGate(), repository,
                (context, snapshot) -> TemplateRouteResult.notMatched(),
                shouldNotGenerateVoucher(), shouldNotRegisterPush());

        EventResult result = useCase.handle(command("E-002"));

        assertThat(result.status()).isEqualTo(EventStatus.NOT_MATCHED);
        assertThat(repository.lastStatus).isEqualTo(EventStatus.NOT_MATCHED);
        assertThat(repository.lastTemplateId).isNull();
        assertThat(repository.lastError).isEqualTo("没有匹配到模板");
    }

    @Test
    void conflicatedRouteMarksEventFailedWithoutTemplateId() {
        StubEventRepository repository = new StubEventRepository(Optional.empty());
        EventGenerationUseCase useCase = new EventGenerationUseCase(
                stubGate(), repository,
                (context, snapshot) -> TemplateRouteResult.conflict("多个模板优先级相同，存在配置冲突"),
                shouldNotGenerateVoucher(), shouldNotRegisterPush());

        EventResult result = useCase.handle(command("E-003"));

        assertThat(result.status()).isEqualTo(EventStatus.FAILED);
        assertThat(repository.lastStatus).isEqualTo(EventStatus.FAILED);
        assertThat(repository.lastTemplateId).isNull();
    }

    @Test
    void voucherFailureMarksEventFailedWithMatchedTemplate() {
        StubEventRepository repository = new StubEventRepository(Optional.empty());
        EventGenerationUseCase useCase = new EventGenerationUseCase(
                stubGate(), repository,
                (context, snapshot) -> TemplateRouteResult.matched(7L, null),
                (eventId, context, snapshot, route) -> VoucherGenerationResult.failure(VoucherGenerationError.AMOUNT_ITEM_MISSING),
                shouldNotRegisterPush());

        EventResult result = useCase.handle(command("E-004"));

        assertThat(result.status()).isEqualTo(EventStatus.FAILED);
        assertThat(result.errorMsg()).contains("缺少模板需要的金额项");
        assertThat(repository.lastStatus).isEqualTo(EventStatus.FAILED);
        assertThat(repository.lastTemplateId).isEqualTo(7L);
    }

    @Test
    void successfulGenerationRegistersPushTaskWithVoucherNumber() {
        StubEventRepository repository = new StubEventRepository(Optional.empty());
        RecordingPushRegistrar registrar = new RecordingPushRegistrar();
        EventGenerationUseCase useCase = new EventGenerationUseCase(
                stubGate(), repository,
                (context, snapshot) -> TemplateRouteResult.matched(7L, null),
                (eventId, context, snapshot, route) -> VoucherGenerationResult.success(88L, "V-001"),
                registrar);

        EventResult result = useCase.handle(command("E-005"));

        assertThat(result.status()).isEqualTo(EventStatus.GENERATED);
        assertThat(result.voucherNo()).isEqualTo("V-001");
        assertThat(repository.lastStatus).isEqualTo(EventStatus.GENERATED);
        assertThat(registrar.tenantId).isEqualTo(1L);
        assertThat(registrar.voucherId).isEqualTo(88L);
        assertThat(registrar.requestNo).isEqualTo("V-001");
    }

    private TenantBookGatePort stubGate() {
        return new TenantBookGatePort() {
            @Override
            public TenantSummary resolveEnabledTenant(String tenantCode) {
                return new TenantSummary(1L);
            }

            @Override
            public TenantBookContext resolveEnabledForUpdate(String tenantCode, String bookCode) {
                return CONTEXT;
            }
        };
    }

    private TemplateRoutePort shouldNotRoute() {
        return (context, snapshot) -> {
            throw new AssertionError("模板路由不应执行");
        };
    }

    private VoucherGenerationPort shouldNotGenerateVoucher() {
        return (eventId, context, snapshot, route) -> {
            throw new AssertionError("凭证生成不应执行");
        };
    }

    private PushTaskRegistrarPort shouldNotRegisterPush() {
        return (tenantId, voucherId, requestNo) -> {
            throw new AssertionError("推送任务不应创建");
        };
    }

    private EventCommand command(String eventNo) {
        return new EventCommand("T001", "loan-core", eventNo, "LOAN", "DISBURSED", "MOCK001",
                LocalDate.of(2026, 12, 8), null, null, null,
                List.of(new EventAmount("PRINCIPAL", BigDecimal.TEN)),
                List.of(new EventDimension("PRODUCT", "P01", "个人消费贷")),
                null);
    }

    private static final class StubEventRepository implements EventRepository {

        private final Optional<EventRecord> existing;
        private int updateRequestCount;
        private int updateResultCount;
        private EventStatus lastStatus;
        private Long lastTemplateId;
        private String lastError;

        private StubEventRepository(Optional<EventRecord> existing) {
            this.existing = existing;
        }

        @Override
        public Optional<EventRecord> findByKey(long tenantId, EventCommand command) {
            return existing;
        }

        @Override
        public EventRecord insert(TenantBookContext context, EventCommand command) {
            return new EventRecord(66L, EventStatus.RECEIVED, null);
        }

        @Override
        public void updateRequest(TenantBookContext context, long eventId, EventCommand command) {
            updateRequestCount++;
        }

        @Override
        public void updateResult(long eventId, EventStatus status, Long matchedTemplateId,
                                 String errorMsg) {
            updateResultCount++;
            lastStatus = status;
            lastTemplateId = matchedTemplateId;
            lastError = errorMsg;
        }

        @Override
        public Optional<String> findVoucherNo(long tenantId, long eventId) {
            return Optional.of("V-001");
        }

        @Override
        public Map<Long, String> findVoucherNos(long tenantId, List<Long> eventIds) {
            return Map.of();
        }
    }

    private static final class RecordingPushRegistrar implements PushTaskRegistrarPort {

        private long tenantId;
        private long voucherId;
        private String requestNo;

        @Override
        public void registerPending(long tenantId, long voucherId, String requestNo) {
            this.tenantId = tenantId;
            this.voucherId = voucherId;
            this.requestNo = requestNo;
        }
    }
}

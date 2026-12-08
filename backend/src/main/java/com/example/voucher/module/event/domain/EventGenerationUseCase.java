package com.example.voucher.module.event.domain;

import java.util.Optional;

/** 业务事件接收、重跑、模板路由和凭证生成的领域用例。 */
public class EventGenerationUseCase {

    private static final String GENERATION_ERROR_PREFIX = "生成分录失败：";

    private final TenantBookGatePort tenantBookGate;
    private final EventRepository eventRepository;
    private final TemplateRoutePort templateRoutePort;
    private final VoucherGenerationPort voucherGenerationPort;
    private final PushTaskRegistrarPort pushTaskRegistrarPort;

    public EventGenerationUseCase(TenantBookGatePort tenantBookGate,
                                  EventRepository eventRepository,
                                  TemplateRoutePort templateRoutePort,
                                  VoucherGenerationPort voucherGenerationPort,
                                  PushTaskRegistrarPort pushTaskRegistrarPort) {
        this.tenantBookGate = tenantBookGate;
        this.eventRepository = eventRepository;
        this.templateRoutePort = templateRoutePort;
        this.voucherGenerationPort = voucherGenerationPort;
        this.pushTaskRegistrarPort = pushTaskRegistrarPort;
    }

    /** 处理一次事件推送；幂等终态直接重放，未完成事件覆盖后重跑。 */
    public EventResult handle(EventCommand command) {
        TenantBookContext context = tenantBookGate.resolveEnabledForUpdate(
                command.tenantCode(), command.bookCode());

        Optional<EventRecord> existing = eventRepository.findByKey(
                context.tenantId(), command);
        if (existing.isPresent() && existing.get().status().isTerminal()) {
            EventRecord event = existing.get();
            String voucherNo = eventRepository.findVoucherNo(context.tenantId(), event.id())
                    .orElse("");
            return EventResult.replayed(command, event.status(), voucherNo);
        }

        long eventId = existing
                .map(EventRecord::id)
                .orElseGet(() -> eventRepository.insert(context, command).id());
        existing.ifPresent(record -> eventRepository.updateRequest(
                context, record.id(), command));

        EventSnapshot snapshot = EventSnapshot.from(command);
        TemplateRouteResult route = templateRoutePort.route(context, snapshot);
        if (route.status() == TemplateRouteStatus.NOT_MATCHED) {
            eventRepository.updateResult(eventId, EventStatus.NOT_MATCHED, null, route.reason());
            return EventResult.notMatched(command, route.reason());
        }
        if (route.status() == TemplateRouteStatus.CONFLICT) {
            eventRepository.updateResult(eventId, EventStatus.FAILED, null, route.reason());
            return EventResult.failed(command, route.reason());
        }

        VoucherGenerationResult generation = voucherGenerationPort.generate(
                eventId, context, snapshot, route);
        if (!generation.success()) {
            String reason = generationErrorMessage(generation.error());
            eventRepository.updateResult(eventId, EventStatus.FAILED,
                    route.templateId(), reason);
            return EventResult.failed(command, reason);
        }

        eventRepository.updateResult(eventId, EventStatus.GENERATED,
                route.templateId(), null);
        pushTaskRegistrarPort.registerPending(
                context.tenantId(), generation.voucherId(), generation.voucherNo());
        return EventResult.generated(command, generation.voucherNo());
    }

    private String generationErrorMessage(VoucherGenerationError error) {
        if (error == VoucherGenerationError.UNBALANCED) {
            return "借贷不平衡";
        }
        if (error == VoucherGenerationError.INVALID_AMOUNT) {
            return GENERATION_ERROR_PREFIX + "金额不合法";
        }
        return GENERATION_ERROR_PREFIX + switch (error) {
            case AMOUNT_ITEM_MISSING -> "缺少模板需要的金额项";
            case UNBALANCED -> "借贷不平衡";
            case INVALID_AMOUNT -> "金额不合法";
            case ACCOUNT_NOT_FOUND -> "科目不存在";
            case ROUTE_NOT_FOUND -> "维度路由未配置";
            case MULTIPLE_BALANCE_RULES -> "存在多条平衡规则";
        };
    }
}

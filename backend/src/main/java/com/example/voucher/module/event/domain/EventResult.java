package com.example.voucher.module.event.domain;

/** 事件用例返回结果。 */
public record EventResult(
        String sourceSystem,
        String sourceEventNo,
        EventStatus status,
        String voucherNo,
        String errorMsg) {

    public static EventResult replayed(EventCommand command, EventStatus status, String voucherNo) {
        return new EventResult(command.sourceSystem(), command.sourceEventNo(), status, voucherNo, "");
    }

    public static EventResult notMatched(EventCommand command, String reason) {
        return new EventResult(command.sourceSystem(), command.sourceEventNo(),
                EventStatus.NOT_MATCHED, "", reason);
    }

    public static EventResult failed(EventCommand command, String reason) {
        return new EventResult(command.sourceSystem(), command.sourceEventNo(),
                EventStatus.FAILED, "", reason);
    }

    public static EventResult generated(EventCommand command, String voucherNo) {
        return new EventResult(command.sourceSystem(), command.sourceEventNo(),
                EventStatus.GENERATED, voucherNo, "");
    }
}

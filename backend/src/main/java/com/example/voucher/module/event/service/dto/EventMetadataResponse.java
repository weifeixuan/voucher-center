package com.example.voucher.module.event.service.dto;

import java.util.List;

/** 事件配置可用的业务模型和事件类型选项。 */
public record EventMetadataResponse(List<Option> bizModels, List<Option> eventTypes) {

    public record Option(String code, String desc) {
    }
}

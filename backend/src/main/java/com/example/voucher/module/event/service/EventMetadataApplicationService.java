package com.example.voucher.module.event.service;

import com.example.voucher.common.enums.BizModel;
import com.example.voucher.common.enums.EventType;
import com.example.voucher.module.event.service.dto.EventMetadataResponse;
import org.springframework.stereotype.Service;

import java.util.Arrays;

/** 业务模型和事件类型的只读元数据。 */
@Service
public class EventMetadataApplicationService {

    public EventMetadataResponse options() {
        return new EventMetadataResponse(
                Arrays.stream(BizModel.values())
                        .map(value -> new EventMetadataResponse.Option(value.name(), value.desc()))
                        .toList(),
                Arrays.stream(EventType.values())
                        .map(value -> new EventMetadataResponse.Option(value.name(), value.desc()))
                        .toList());
    }
}

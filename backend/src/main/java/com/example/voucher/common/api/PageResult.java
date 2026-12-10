package com.example.voucher.common.api;

import java.util.List;

/** 分页查询结果。 */
public record PageResult<T>(List<T> items, long total, int page, int size) {

    public PageResult {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
